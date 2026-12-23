package org.ericlps

import com.intellij.ide.IconProvider
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.IconLoader
import com.intellij.psi.PsiElement
import org.jetbrains.kotlin.asJava.classes.KtLightClass
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtEnumEntry
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtSuperTypeCallEntry
import javax.swing.Icon

/**
 * Ícones das declarações Kotlin. Só é registrado quando o plugin do Kotlin está ativo (ver kotlin-support.xml).
 *
 * Lê apenas a sintaxe (PSI), sem resolver tipos: funciona igual em K1 e K2 e também durante a indexação.
 */
class KotlinLayerIconProvider : IconProvider(), DumbAware {

    override fun getIcon(element: PsiElement, flags: Int): Icon? = when (element) {
        is KtFile -> iconeDeArquivo(element)
        is KtClassOrObject -> iconeDeClasse(element)
        // Visão Java de uma classe Kotlin: sem isto ela cairia no LayerIconProvider e viraria um Duke.
        is KtLightClass -> element.kotlinOrigin?.let(::iconeDeClasse)
        else -> null
    }

    private fun iconeDeArquivo(arquivo: KtFile): Icon? {
        // build.gradle.kts e afins já têm ícone próprio.
        if (LayerIconProvider.iconePorNomeDeArquivo(arquivo.name) != null) return null
        if (arquivo.isScript()) return SCRIPT_ICON

        // Como no Java: um arquivo com uma única classe de mesmo nome mostra o ícone da classe.
        val classe = arquivo.declarations.singleOrNull() as? KtClassOrObject
        if (classe != null && classe.name == arquivo.name.substringBeforeLast('.')) {
            return iconeDeClasse(classe)
        }
        return FILE_ICON
    }

    private fun iconeDeClasse(classe: KtClassOrObject): Icon? {
        // Constantes de enum e "object : Tipo { }" não são declarações de tipo.
        if (classe is KtEnumEntry) return null
        if (classe is KtObjectDeclaration && classe.isObjectLiteral()) return null

        return LayerIconProvider.comSelo(iconeBase(classe), classe.name)
    }

    private fun iconeBase(classe: KtClassOrObject): Icon {
        val ktClass = classe as? KtClass
        return when {
            ktClass?.isEnum() == true -> ENUM_ICON
            classe.isAnnotation() -> ANNOTATION_ICON
            ktClass?.isInterface() == true -> INTERFACE_ICON
            ehExcecao(classe) -> EXCEPTION_ICON
            classe is KtObjectDeclaration -> OBJECT_ICON
            classe.isData() -> DATA_CLASS_ICON
            ktClass?.isSealed() == true -> SEALED_ICON
            else -> CLASS_ICON
        }
    }

    /**
     * Decide pelo nome, porque resolver a hierarquia exigiria a Analysis API: a superclasse parece uma exceção,
     * ou a própria classe se chama `...Exception` e herda de alguma classe.
     */
    private fun ehExcecao(classe: KtClassOrObject): Boolean {
        val supertipos = classe.superTypeListEntries
        if (supertipos.any { pareceExcecao(it.typeAsUserType?.referencedName) }) return true
        return classe.name?.endsWith("Exception") == true && supertipos.any { it is KtSuperTypeCallEntry }
    }

    private fun pareceExcecao(nome: String?): Boolean =
        nome != null && (nome.endsWith("Exception") || nome in RAIZES_DE_ERRO)

    private companion object {
        val CLASS_ICON = icone("kotlin-class")
        val INTERFACE_ICON = icone("kotlin-interface")
        val DATA_CLASS_ICON = icone("kotlin-data-class")
        val ENUM_ICON = icone("kotlin-enum")
        val ANNOTATION_ICON = icone("kotlin-annotation")
        val EXCEPTION_ICON = icone("kotlin-exception")
        val OBJECT_ICON = icone("kotlin-object")
        val SEALED_ICON = icone("kotlin-sealed")
        val FILE_ICON = icone("kotlin-file")
        val SCRIPT_ICON = icone("kotlin-script")

        // "Error" não entra como sufixo: sealed classes como UiError são comuns e não são Throwable.
        val RAIZES_DE_ERRO = setOf("Throwable", "Error", "AssertionError", "NotImplementedError")

        fun icone(nome: String): Icon =
            IconLoader.getIcon("/icons/$nome.svg", KotlinLayerIconProvider::class.java)
    }
}
