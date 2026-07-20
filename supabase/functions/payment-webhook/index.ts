import Stripe from "npm:stripe@17";
import { corsHeaders } from "../_shared/cors.ts";
import { createAdminClient } from "../_shared/admin.ts";

const stripeSecret = Deno.env.get("STRIPE_SECRET_KEY");
const stripeWebhookSecret = Deno.env.get("STRIPE_WEBHOOK_SECRET");
const stripe = stripeSecret ? new Stripe(stripeSecret, { apiVersion: "2024-12-18.acacia" }) : null;

async function handleStripe(request: Request, rawBody: string) {
  if (!stripe || !stripeWebhookSecret) throw new Error("Stripe secrets are not configured.");
  const signature = request.headers.get("stripe-signature");
  if (!signature) throw new Error("Missing Stripe signature.");

  const event = await stripe.webhooks.constructEventAsync(rawBody, signature, stripeWebhookSecret);
  const supabase = createAdminClient();

  if (event.type === "invoice.paid" || event.type === "invoice.payment_failed") {
    const invoice = event.data.object as Stripe.Invoice;
    const schoolId = invoice.metadata?.school_id;
    if (!schoolId) throw new Error("Stripe invoice does not contain metadata.school_id.");

    const status = event.type === "invoice.paid" ? "PAID" : "OPEN";
    const { error } = await supabase.from("platform_invoices").upsert({
      school_id: schoolId,
      provider: "STRIPE",
      provider_invoice_id: invoice.id,
      number: invoice.number ?? invoice.id,
      currency: invoice.currency.toUpperCase(),
      subtotal_cents: invoice.subtotal ?? 0,
      tax_cents: (invoice.total_tax_amounts ?? []).reduce((sum, item) => sum + item.amount, 0),
      total_cents: invoice.total ?? 0,
      status,
      due_at: invoice.due_date ? new Date(invoice.due_date * 1000).toISOString() : null,
      paid_at: event.type === "invoice.paid" ? new Date().toISOString() : null,
      invoice_url: invoice.hosted_invoice_url,
    }, { onConflict: "provider,provider_invoice_id" });
    if (error) throw error;
  }

  if (event.type === "customer.subscription.updated" || event.type === "customer.subscription.deleted") {
    const subscription = event.data.object as Stripe.Subscription;
    const schoolId = subscription.metadata?.school_id;
    if (!schoolId) throw new Error("Stripe subscription does not contain metadata.school_id.");

    const statusMap: Record<string, string> = {
      active: "ACTIVE", trialing: "TRIALING", past_due: "PAST_DUE", paused: "PAUSED",
      canceled: "CANCELLED", unpaid: "SUSPENDED", incomplete: "PAST_DUE", incomplete_expired: "EXPIRED",
    };
    const { error } = await supabase.from("subscriptions").update({
      status: statusMap[subscription.status] ?? "PAST_DUE",
      provider: "STRIPE",
      provider_customer_id: String(subscription.customer),
      provider_subscription_id: subscription.id,
      current_period_start: new Date(subscription.current_period_start * 1000).toISOString(),
      current_period_end: new Date(subscription.current_period_end * 1000).toISOString(),
      renews_at: new Date(subscription.current_period_end * 1000).toISOString(),
      cancelled_at: subscription.canceled_at ? new Date(subscription.canceled_at * 1000).toISOString() : null,
    }).eq("school_id", schoolId);
    if (error) throw error;
  }

  return { received: true, id: event.id };
}

async function handleProviderAdapter(request: Request, rawBody: string, provider: string) {
  // Mercado Pago, Flutterwave e Paystack possuem esquemas de assinatura próprios.
  // Este adaptador seguro não aceita eventos sem um segredo configurado. Implemente
  // a validação oficial de cada provedor antes de ativá-lo em produção.
  const expected = Deno.env.get(`${provider.toUpperCase()}_WEBHOOK_SECRET`);
  const received = request.headers.get("x-theos-webhook-secret");
  if (!expected || !received || expected !== received) throw new Error(`Invalid ${provider} webhook signature.`);
  console.log(`${provider} webhook accepted for adapter implementation`, rawBody.length);
  return { received: true, provider, adapter: "pending-provider-specific-mapping" };
}

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return Response.json({ error: "METHOD_NOT_ALLOWED" }, { status: 405, headers: corsHeaders });

  const provider = new URL(request.url).searchParams.get("provider")?.toLowerCase() ?? "stripe";
  const rawBody = await request.text();

  try {
    const result = provider === "stripe"
      ? await handleStripe(request, rawBody)
      : await handleProviderAdapter(request, rawBody, provider);
    return Response.json(result, { status: 200, headers: corsHeaders });
  } catch (error) {
    console.error("payment webhook failed", { provider, error });
    return Response.json({ error: "WEBHOOK_REJECTED", message: String(error) }, { status: 400, headers: corsHeaders });
  }
});
