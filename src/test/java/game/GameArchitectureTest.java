package game;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "game", importOptions = ImportOption.DoNotIncludeTests.class)
class GameArchitectureTest {

    @ArchTest
    static final ArchRule domainDependsOnNothingOutsideItself =
            noClasses().that().resideInAPackage("game.domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "game.application..", "game.infrastructure..", "game.api..", "api..",
                            "jakarta..", "com.fasterxml..");

    @ArchTest
    static final ArchRule applicationDoesNotKnowInfrastructureOrApi =
            noClasses().that().resideInAPackage("game.application..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "game.infrastructure..", "game.api..", "api..",
                            "jakarta..", "com.fasterxml..");

    @ArchTest
    static final ArchRule onlyTheInfrastructureTalksToOtherContexts =
            noClasses().that().resideInAnyPackage("game.domain..", "game.application..")
                    .should().dependOnClassesThat().resideInAnyPackage("hero..", "player..", "lobby..", "item..");

    @ArchTest
    static final ArchRule infrastructureOnlyUsesThePublicApplicationLayerOfHero =
            noClasses().that().resideInAPackage("game.infrastructure..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "hero.domain..", "hero.infrastructure..", "hero.api..",
                            "player..", "lobby..", "item..");
}
