import { corsHeaders } from "../_shared/cors.ts";
import { createUserClient } from "../_shared/admin.ts";

type CreateSchoolBody = {
  slug: string;
  officialName: string;
  tradeName?: string;
  countryCode: string;
  city?: string;
  addressLine?: string;
  institutionalEmail: string;
  phone?: string;
  website?: string;
  taxId?: string;
  administrativeContactName: string;
  administrativeContactEmail: string;
  planCode?: "FREE" | "BASIC" | "PREMIUM";
};

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return Response.json({ error: "METHOD_NOT_ALLOWED" }, { status: 405, headers: corsHeaders });

  try {
    const authorization = request.headers.get("Authorization");
    if (!authorization) return Response.json({ error: "AUTH_REQUIRED" }, { status: 401, headers: corsHeaders });

    const body = (await request.json()) as CreateSchoolBody;
    const required = [body.slug, body.officialName, body.countryCode, body.institutionalEmail,
      body.administrativeContactName, body.administrativeContactEmail];
    if (required.some((value) => !value?.trim())) {
      return Response.json({ error: "VALIDATION_ERROR", message: "Campos obrigatórios em falta." }, { status: 400, headers: corsHeaders });
    }

    const supabase = createUserClient(authorization);
    const { data, error } = await supabase.rpc("create_school_for_current_user", {
      p_slug: body.slug,
      p_official_name: body.officialName,
      p_trade_name: body.tradeName ?? "",
      p_country_code: body.countryCode,
      p_city: body.city ?? "",
      p_address_line: body.addressLine ?? "",
      p_institutional_email: body.institutionalEmail,
      p_phone: body.phone ?? "",
      p_website: body.website ?? "",
      p_tax_id: body.taxId ?? "",
      p_administrative_contact_name: body.administrativeContactName,
      p_administrative_contact_email: body.administrativeContactEmail,
      p_plan_code: body.planCode ?? "FREE",
    });

    if (error) throw error;
    return Response.json({ data: { schoolId: data } }, { status: 201, headers: corsHeaders });
  } catch (error) {
    console.error("create-school failed", error);
    return Response.json({ error: "CREATE_SCHOOL_FAILED", message: String(error) }, { status: 500, headers: corsHeaders });
  }
});
