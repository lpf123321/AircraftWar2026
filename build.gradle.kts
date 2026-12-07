plugins {
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

application {
    mainClass.set("edu.hitsz.server.GameServer")
}

dependencies {
    implementation("com.google.code.gson:gson:2.11.0")
}
