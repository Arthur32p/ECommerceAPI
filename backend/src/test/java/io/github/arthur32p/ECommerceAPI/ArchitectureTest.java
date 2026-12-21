package io.github.arthur32p.ECommerceAPI;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleName;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.base.DescribedPredicate.not;


@AnalyzeClasses(
        packages = "io.github.arthur32p.ECommerceAPI",
        importOptions = ImportOption.DoNotIncludeTests.class
)
public class ArchitectureTest {

    @ArchTest
    static final ArchRule semCiclosEntreModulos =
            slices().matching("io.github.arthur32p.ECommerceAPI.(*)..")
                    .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule pedidoNaoAcessaRepositoriosExternos =
            noClasses().that().resideInAPackage("..pedido..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..produto.repository..", "..carrinho.repository..", "..auth.repository..", "..pagamento.repository..");

    @ArchTest
    static final ArchRule carrinhoNaoAcessaRepositoriosExternos =
            noClasses().that().resideInAPackage("..carrinho..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..produto.repository..", "..pedido.repository..", "..auth.repository..", "..pagamento.repository..");

    @ArchTest
    static final ArchRule pedidoECarrinhoNaoDependemDeEntidadesExternas =
            noClasses().that().resideInAnyPackage("..pedido..", "..carrinho..")
                    .should().dependOnClassesThat(
                            resideInAnyPackage("..produto.model..", "..auth.model..")
                                    .and(not(simpleName("UserAuthenticated")))
                    );
}