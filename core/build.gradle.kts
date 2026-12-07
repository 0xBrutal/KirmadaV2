plugins {
    id("java-library")
}
java {
    sourceCompatibility = JavaVersion.VERSION_14
    targetCompatibility = JavaVersion.VERSION_14
}

dependencies{
    implementation(libs.jsoup)
    implementation(libs.okhttp)
    implementation(libs.okhttp.dns)
    implementation(libs.gson)
}