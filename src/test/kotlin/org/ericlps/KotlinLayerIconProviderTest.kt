package org.ericlps

import com.intellij.ide.IconProvider
import com.intellij.openapi.util.IconLoader
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiJavaFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase
import com.intellij.ui.LayeredIcon
import org.jetbrains.kotlin.asJava.toLightClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtFile
import javax.swing.Icon

class KotlinLayerIconProviderTest : LightJavaCodeInsightFixtureTestCase() {

    fun testTiposDeDeclaracao() {
        verificaClasse("class A", "kotlin-class")
        verificaClasse("@JvmInline value class A(val v: Int)", "kotlin-class")
        verificaClasse("interface A", "kotlin-interface")
        verificaClasse("sealed interface A", "kotlin-interface")
        verificaClasse("data class A(val v: Int)", "kotlin-data-class")
        verificaClasse("enum class A { X }", "kotlin-enum")
        verificaClasse("annotation class A", "kotlin-annotation")
        verificaClasse("object A", "kotlin-object")
        verificaClasse("data object A", "kotlin-object")
        verificaClasse("sealed class A", "kotlin-sealed")
    }

    fun testExcecoes() {
        verificaClasse("class A : RuntimeException()", "kotlin-exception")
        verificaClasse("class A : java.io.IOException()", "kotlin-exception")
        verificaClasse("class A : Throwable()", "kotlin-exception")
        verificaClasse("sealed class A(m: String) : Exception(m)", "kotlin-exception")
        verificaClasse("class SaldoException : ErroDeNegocio()", "kotlin-exception")
        // Só o nome não basta, e "Error" sozinho não indica Throwable.
        verificaClasse("class SaldoException", "kotlin-class")
        verificaClasse("class SemRede : UiError()", "kotlin-class")
    }

    fun testSelos() {
        verificaClasse("class UsuarioService", "kotlin-class", "badge-service")
        verificaClasse("interface UsuarioRepository", "kotlin-interface", "badge-repository")
        verificaClasse("data class UsuarioDto(val v: Int)", "kotlin-data-class", "badge-dto")
    }

    fun testConstanteDeEnumEObjetoAnonimoFicamComIconePadrao() {
        assertNull(iconeDe(classes("enum class A { X }")[1]))
        assertNull(iconeDe(classes("val a = object : Runnable { override fun run() {} }")[0]))
    }

    fun testArquivos() {
        verificaIcone(iconeDe(arquivo("Usuario.kt", "class Usuario")), "kotlin-class")
        verificaIcone(iconeDe(arquivo("Extensoes.kt", "fun a() {}")), "kotlin-file")
        verificaIcone(iconeDe(arquivo("Usuario.kt", "class Usuario\nfun a() {}")), "kotlin-file")
        verificaIcone(iconeDe(arquivo("tarefa.kts", "println()")), "kotlin-script")
        verificaIcone(iconeDe(arquivo("build.gradle.kts", "")), "file-gradle")
    }

    fun testLightClassUsaKodeeEJavaContinuaComDuke() {
        val light = classes("class A")[0].toLightClass()!!
        verificaIcone(iconeDe(light), "kotlin-class")

        val java = myFixture.configureByText("B.java", "class B {}") as PsiJavaFile
        verificaIcone(iconeDe(java.classes[0]), "class")
    }

    private fun verificaClasse(codigo: String, base: String, selo: String? = null) =
        verificaIcone(iconeDe(classes(codigo)[0]), base, selo)

    private fun arquivo(nome: String, codigo: String) = myFixture.configureByText(nome, codigo) as KtFile

    private fun classes(codigo: String): List<KtClassOrObject> =
        PsiTreeUtil.collectElementsOfType(arquivo("Teste.kt", codigo), KtClassOrObject::class.java).toList()

    /** Percorre os providers do plugin na ordem registrada, para cobrir também o plugin.xml. */
    private fun iconeDe(elemento: PsiElement): Icon? =
        IconProvider.EXTENSION_POINT_NAME.extensionList
            .filter { it.javaClass.packageName == "org.ericlps" }
            .also { assertEquals(2, it.size) }
            .firstNotNullOfOrNull { it.getIcon(elemento, 0) }

    private fun verificaIcone(icone: Icon?, base: String, selo: String? = null) {
        val camadas = (icone as? LayeredIcon)?.allLayers?.toList() ?: listOf(icone)
        assertEquals(listOfNotNull(base, selo).map(::carrega), camadas)
    }

    private fun carrega(nome: String) = IconLoader.getIcon("/icons/$nome.svg", LayerIconProvider::class.java)
}
