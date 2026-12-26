package com.example.gymtracker.ui.i18n

fun getStringsForLanguage(language: AppLanguage): AppStrings {
    return when (language) {
        AppLanguage.RUSSIAN -> StringsRu
        AppLanguage.UKRAINIAN -> StringsUk
        AppLanguage.GEORGIAN -> StringsKa
    }
}

fun localizeMuscleGroupName(originalName: String, strings: AppStrings): String {
    return when (originalName) {
        "Грудь" -> strings.mgChest
        "Спина" -> strings.mgBack
        "Ноги" -> strings.mgLegs
        "Плечи" -> strings.mgShoulders
        "Бицепс" -> strings.mgBiceps
        "Трицепс" -> strings.mgTriceps
        "Пресс" -> strings.mgAbs
        else -> originalName
    }
}
