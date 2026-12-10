package com.waleedahmedja.moneypit.data.db

/** Predefined categories. Fixed IDs keep them stable across installs and backups. */
object DefaultCategories {
    data class Seed(val id: String, val name: String, val type: CategoryType, val iconId: String)

    val all: List<Seed> = listOf(
        Seed("cat_food", "Food", CategoryType.EXPENSE, "food"),
        Seed("cat_transport", "Transport", CategoryType.EXPENSE, "transport"),
        Seed("cat_shopping", "Shopping", CategoryType.EXPENSE, "shopping"),
        Seed("cat_bills", "Bills", CategoryType.EXPENSE, "bills"),
        Seed("cat_education", "Education", CategoryType.EXPENSE, "education"),
        Seed("cat_entertainment", "Entertainment", CategoryType.EXPENSE, "entertainment"),
        Seed("cat_health", "Health", CategoryType.EXPENSE, "health"),
        Seed("cat_home", "Home", CategoryType.EXPENSE, "home"),
        Seed("cat_other", "Other", CategoryType.EXPENSE, "other"),
        Seed("cat_salary", "Salary", CategoryType.INCOME, "salary"),
        Seed("cat_freelance", "Freelance", CategoryType.INCOME, "freelance"),
        Seed("cat_business", "Business", CategoryType.INCOME, "business"),
        Seed("cat_gift", "Gift", CategoryType.INCOME, "gift"),
        Seed("cat_other_income", "Other income", CategoryType.INCOME, "other")
    )
}
