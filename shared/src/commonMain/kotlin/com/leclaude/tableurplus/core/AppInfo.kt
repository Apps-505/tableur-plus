package com.leclaude.tableurplus.core

/**
 * Ce que la plateforme sait de l'application. [version] : numéro affiché dans « À propos ». [device] : téléphone ou
 * navigateur, joint au signalement d'un problème.
 */
data class AppInfo(val version: String, val device: String)
