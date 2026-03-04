package ru.otus.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.psiUtil.getQualifiedExpressionForSelector

class GlobalScopeRule(config: Config) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.CodeSmell,
        description = "Avoid using GlobalScope",
        debt = Debt.FIVE_MINS
    )

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        if (!checkLaunchOrAsync(expression)) return
        if (!hasGlobalScope(expression)) return

        report(
            CodeSmell(
                issue = issue,
                entity = Entity.from(expression),
                message = "Do not use GlobalScope.${expression.calleeExpression?.text}; use structured concurrency."
            )
        )
    }

    private fun checkLaunchOrAsync(expression: KtCallExpression): Boolean {
        val text = expression.calleeExpression?.text ?: return false
        return text == "launch" || text == "async"
    }

    private fun hasGlobalScope(expression: KtCallExpression): Boolean {
        val qualified = expression.getQualifiedExpressionForSelector() ?: return false

        return qualified.receiverExpression.text == "GlobalScope"
    }
}
