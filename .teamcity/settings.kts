import jetbrains.buildServer.configs.kotlin.*
import jetbrains.buildServer.configs.kotlin.buildSteps.dotnetRestore
import jetbrains.buildServer.configs.kotlin.buildSteps.dotnetBuild
//import jetbrains.buildServer.configs.kotlin.buildSteps.dotnetTest
import jetbrains.buildServer.configs.kotlin.buildSteps.dotnetVsTest
//import jetbrains.buildServer.configs.kotlin.buildSteps.dotnetPublish
import jetbrains.buildServer.configs.kotlin.triggers.vcs
import jetbrains.buildServer.configs.kotlin.vcs.GitVcsRoot

version="2025.11"

project {
    description = "C# Application Pipeline - managed via Kotlin DSL Versioned Settings"

    vcsRoot(AppRepo)

    buildType(Restore)
    buildType(Build)
    buildType(Test)

    buildTypesOrder = arrayListOf(Restore, Build, Test)
}

object AppRepo : GitVcsRoot({
    name = "Application Repository"
    url = "%app.repo.url%"
    branch = "refs/heads/main"
    branchSpec = """
        +:refs/heads/main
        +:refs/heads/feature/*
    """.trimIndent()
    authMethod = password {
        userName = "%app.repo.username%"
        password = "%app.repo.password%"
    }    
})


object Restore: BuildType({
    name = "Restore"
    description = "Nuget package restore"

    vcs {
        root(AppRepo)
        cleanCheckout = true
    }

    steps {
        dotnetRestore {
            name = "Nuget Restore"
            projects = "**/*.sln"
        }
    }

    triggers {
        vcs {
            branchFilter = "+:refs/heads/main\n+:refs/heads/feature/*"
        }
    }

    requirements {
        exists("DotNetCLI_Path")
    }
})

object Build : BuildType({
    name = "Build"
    description = "Compile the solution"

    vcs {
        root(AppRepo)
    }

    steps {
        dotnetBuild {
            name = "Build Solution"
            projects = "**/*.sln"
            configuration = "%dotnet.configuration%"
            args = "--no-restore"
        }
    }

    dependencies {
        snapshot(Restore) {
            onDependencyFailure = FailureAction.FAIL_TO_START
        }
    }

    requirements {
        exists("DotNetCLI_Path")
    }
})

object Test: BuildType({
    name = "Test"
    description = "Run Unit Tests"

    vcs {
        root(AppRepo)
    }

    steps {
        dotnetVsTest {
            name = "Unit Tests"
            assemblies = "**/*.Tests.dll"
            args = "--Blame --ResultsDirectory:%teamcity.build.checkoutDir%/TestResults"
        }
    }

    dependencies {
        snapshot(Build) {
            onDependencyFailure = FailureAction.FAIL_TO_START
        }
    }

    requirements {
        exists("DotNetCLI_Path")
    }
})