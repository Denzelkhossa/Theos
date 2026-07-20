package com.theoslms.app.features.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.theoslms.app.core.design.Gold
import com.theoslms.app.core.design.Navy
import com.theoslms.app.core.model.SessionUser
import com.theoslms.app.core.model.UserRole
import com.theoslms.app.features.auth.BrandMark

data class AppNavItem(val route: String, val label: String, val icon: ImageVector)

fun navItemsFor(role: UserRole): List<AppNavItem> = when (role) {
    UserRole.STUDENT -> listOf(
        AppNavItem("home", "Início", Icons.Rounded.Home),
        AppNavItem("catalog", "Cursos", Icons.Rounded.AutoStories),
        AppNavItem("study", "Estudar", Icons.Rounded.PlayCircle),
        AppNavItem("library", "Biblioteca", Icons.Rounded.LocalLibrary),
        AppNavItem("profile", "Perfil", Icons.Rounded.Person)
    )
    UserRole.GUARDIAN -> listOf(
        AppNavItem("home", "Início", Icons.Rounded.Home),
        AppNavItem("notifications", "Avisos", Icons.Rounded.Notifications),
        AppNavItem("profile", "Perfil", Icons.Rounded.Person)
    )
    UserRole.TEACHER -> listOf(
        AppNavItem("home", "Painel", Icons.Rounded.Dashboard),
        AppNavItem("manage_courses", "Cursos", Icons.Rounded.VideoLibrary),
        AppNavItem("attendance", "Presença", Icons.Rounded.FactCheck),
        AppNavItem("grades", "Notas", Icons.Rounded.Grading),
        AppNavItem("videos", "Vídeos", Icons.Rounded.Movie)
    )
    UserRole.SECRETARY -> listOf(
        AppNavItem("home", "Painel", Icons.Rounded.Dashboard),
        AppNavItem("operations", "Operações", Icons.Rounded.AccountTree),
        AppNavItem("manage_users", "Alunos", Icons.Rounded.Groups),
        AppNavItem("attendance", "Presença", Icons.Rounded.FactCheck),
        AppNavItem("communications", "Avisos", Icons.Rounded.Campaign)
    )
    UserRole.FINANCE -> listOf(
        AppNavItem("home", "Painel", Icons.Rounded.Dashboard),
        AppNavItem("tuition", "Mensalidades", Icons.Rounded.ReceiptLong),
        AppNavItem("payments", "Transações", Icons.Rounded.Payments),
        AppNavItem("manage_users", "Alunos", Icons.Rounded.Groups),
        AppNavItem("reports", "Relatórios", Icons.Rounded.Assessment)
    )
    UserRole.SCHOOL_ADMIN, UserRole.SCHOOL_OWNER -> listOf(
        AppNavItem("home", "Painel", Icons.Rounded.Dashboard),
        AppNavItem("operations", "Operações", Icons.Rounded.AccountTree),
        AppNavItem("manage_courses", "Cursos", Icons.Rounded.VideoLibrary),
        AppNavItem("manage_users", "Pessoas", Icons.Rounded.Groups),
        AppNavItem("payments", "Financeiro", Icons.Rounded.Payments)
    )
    UserRole.SUPER_ADMIN -> listOf(
        AppNavItem("home", "Visão geral", Icons.Rounded.SpaceDashboard),
        AppNavItem("schools", "Escolas", Icons.Rounded.Domain),
        AppNavItem("plans", "Planos", Icons.Rounded.WorkspacePremium),
        AppNavItem("payments", "Faturação", Icons.Rounded.AccountBalance),
        AppNavItem("profile", "Conta", Icons.Rounded.Person)
    )
}

@Composable
fun AdaptiveAppShell(
    user: SessionUser,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    val items = navItemsFor(user.role)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val expanded = maxWidth >= 720.dp
        if (expanded) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().width(108.dp).padding(vertical = 14.dp),
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = .78f),
                    header = {
                        BrandMark(48.dp)
                        Spacer(Modifier.height(18.dp))
                    }
                ) {
                    items.forEach { item ->
                        NavigationRailItem(
                            selected = currentRoute == item.route,
                            onClick = { onNavigate(item.route) },
                            icon = { Icon(item.icon, item.label) },
                            label = { Text(item.label, maxLines = 1) }
                        )
                    }
                }
                Box(Modifier.weight(1f)) { content(PaddingValues()) }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = .92f),
                        tonalElevation = 0.dp,
                        shadowElevation = 14.dp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
                            items.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onNavigate(item.route) },
                                    icon = {
                                        Box(
                                            Modifier.then(
                                                if (item.route == "study") Modifier.size(42.dp).background(
                                                    if (selected) MaterialTheme.colorScheme.primary else Navy,
                                                    RoundedCornerShape(15.dp)
                                                ) else Modifier
                                            ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(item.icon, item.label, tint = if (item.route == "study") Gold else LocalContentColor.current)
                                        }
                                    },
                                    label = { Text(item.label) },
                                    alwaysShowLabel = currentRoute == item.route
                                )
                            }
                        }
                    }
                }
            ) { padding -> content(padding) }
        }
    }
}
