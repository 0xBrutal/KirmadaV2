plugins {
    id("application")
}

dependencies {
    implementation(project(":core"))
}

application {
    mainClass.set("com.xbrutal.testrunner.TestRunner")
}