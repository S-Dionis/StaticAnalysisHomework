package ru.otus.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import io.gitlab.arturbosch.detekt.rules.fqNameOrNull
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.psiUtil.forEachDescendantOfType
import org.jetbrains.kotlin.psi.psiUtil.parents
import org.jetbrains.kotlin.resolve.BindingContext
import org.jetbrains.kotlin.types.KotlinType
import org.jetbrains.kotlin.types.TypeConstructor
import org.jetbrains.kotlin.types.typeUtil.supertypes

class TopLevelCoroutineInSuspendFunRule(config: Config) : Rule(config) {
    override val issue: Issue = Issue(
        id = javaClass.simpleName,
        severity = Severity.CodeSmell,
        description = "Avoid running top level coroutines inside suspend functions",
        debt = Debt.FIVE_MINS
    )


    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)

        if (!function.hasModifier(KtTokens.SUSPEND_KEYWORD)) return
        if (bindingContext == BindingContext.EMPTY) return

        val functionBody = function.bodyExpression ?: return

        functionBody.forEachDescendantOfType<KtCallExpression> { callExpression ->
            if (isAsyncOrLaunch(callExpression) && !insideScope(callExpression)) {
                val call = bindingContext[BindingContext.CALL, callExpression.calleeExpression]
                    ?: return@forEachDescendantOfType
                val resolvedCall = bindingContext[BindingContext.RESOLVED_CALL, call]
                    ?: return@forEachDescendantOfType
                val receiverType = resolvedCall.dispatchReceiver?.type ?: resolvedCall.extensionReceiver?.type
                    ?: return@forEachDescendantOfType

                if (isCoroutineScopeOrChild(receiverType, mutableSetOf())) {
                    report(
                        CodeSmell(
                            issue = issue,
                            entity = Entity.from(callExpression),
                            message = "Avoid running top level coroutines inside suspend functions"
                        )
                    )
                }
            }
        }
    }

    private fun isCoroutineScopeOrChild(
        type: KotlinType,
        visited: MutableSet<TypeConstructor>
    ): Boolean {
        if (!visited.add(type.constructor)) return false

        if (type.fqNameOrNull()?.asString() == "kotlinx.coroutines.CoroutineScope") {
            return true
        }

        return type.supertypes().any { superType ->
            isCoroutineScopeOrChild(superType, visited)
        }
    }

    private fun insideScope(callExpression: KtCallExpression): Boolean {
        return callExpression.parents
            .filterIsInstance<KtCallExpression>()
            .any { parentExpression ->
                return@any !isInsideCoroutineOrSupervisorScope(parentExpression)
            }
    }

    private fun isInsideCoroutineOrSupervisorScope(callExpression: KtCallExpression): Boolean {
        val text = callExpression.text ?: return false
        return text == "coroutineScope" || text == "supervisorScope"
    }

    private fun isAsyncOrLaunch(expression: KtCallExpression): Boolean {
        val text = expression.calleeExpression?.text ?: return false
        return text == "async" || text == "launch"
    }

}
