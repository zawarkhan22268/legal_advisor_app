package com.legal.aichatbot.domain.model

enum class ThemeMode(val key: String, val labelEn: String, val labelUr: String) {
    SYSTEM("SYSTEM", "System Default", "سسٹم ڈیفالٹ"),
    LIGHT("LIGHT", "Light", "لائٹ"),
    DARK("DARK", "Dark", "ڈارک");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val jurisdiction: String = "United States",
    val language: String = "en",
    val voiceTtsEnabled: Boolean = true
)

enum class LegalTopic(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val starterPromptEn: String,
    val starterPromptUr: String
) {
    FAMILY(
        id = "family",
        titleEn = "Family",
        titleUr = "خاندانی",
        starterPromptEn = "I need guidance on a Family Law matter (such as custody, marriage, or inheritance). What are my general rights and key steps?",
        starterPromptUr = "مجھے خاندانی قانون (جیسے تحویل، نکاح، یا وراثت) کے بارے میں رہنمائی چاہیے۔ میرے بنیادی حقوق کیا ہیں؟"
    ),
    EMPLOYMENT(
        id = "employment",
        titleEn = "Employment",
        titleUr = "ملازمت",
        starterPromptEn = "I have an Employment Law question regarding workplace rights, termination, or wages. What protections apply?",
        starterPromptUr = "مجھے ملازمت کے قانون، تنخواہ یا برطرفی کے حقوق کے بارے میں سوال پوچھنا ہے۔"
    ),
    PROPERTY(
        id = "property",
        titleEn = "Property",
        titleUr = "جائیداد",
        starterPromptEn = "I have a Property & Real Estate question about leases, tenant rights, or ownership transfers. Can you explain the basics?",
        starterPromptUr = "مجھے جائیداد، کرایہ داری یا ملکیت کی منتقلی کے بارے میں قانونی معلومات چاہییں۔"
    ),
    CONTRACTS(
        id = "contracts",
        titleEn = "Contracts",
        titleUr = "معاہدے",
        starterPromptEn = "I need help understanding a Contract Law issue such as breach of contract, clauses, or enforceability.",
        starterPromptUr = "مجھے معاہدے کے قانون اور شرائط کی خلاف ورزی کے بارے میں سمجھنا ہے۔"
    ),
    CRIMINAL(
        id = "criminal",
        titleEn = "Criminal",
        titleUr = "فوجداری",
        starterPromptEn = "I want to understand basic rights and procedures under Criminal Law (such as FIR, bail, or legal representation).",
        starterPromptUr = "مجھے فوجداری قانون کے تحت بنیادی حقوق اور طریقہ کار کے بارے میں جاننا ہے۔"
    ),
    CONSUMER_RIGHTS(
        id = "consumer",
        titleEn = "Consumer Rights",
        titleUr = "صارف کے حقوق",
        starterPromptEn = "I have a Consumer Rights issue involving a defective product, refund dispute, or unfair business practice. What are my options?",
        starterPromptUr = "مجھے صارف کے حقوق، رقم کی واپسی یا ناقص مصنوعات کے بارے میں رہنمائی چاہیے۔"
    );

    companion object {
        fun fromId(id: String?): LegalTopic? = entries.firstOrNull { it.id == id }
    }
}

data class ChatAiResponse(
    val answer: String,
    val suggestedFollowUps: List<String> = emptyList()
)

data class DocumentAnalysisResult(
    val fileName: String,
    val summary: String,
    val keyDatesAndObligations: List<String>,
    val risksAndRedFlags: List<String>,
    val analyzedAt: Long = System.currentTimeMillis()
)

data class TemplateField(
    val key: String,
    val label: String,
    val placeholder: String,
    val isMultiline: Boolean = false,
    val required: Boolean = true
)

data class LegalTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val fields: List<TemplateField>
)

data class GlossaryTerm(
    val term: String,
    val category: String,
    val definition: String
)

object LegalCatalog {
    val jurisdictions = listOf(
        "United States",
        "Pakistan",
        "United Kingdom",
        "Canada",
        "European Union",
        "Australia",
        "India",
        "United Arab Emirates",
        "General / International"
    )

    val templates = listOf(
        LegalTemplate(
            id = "nda",
            title = "Non-Disclosure Agreement (NDA)",
            subtitle = "Protect confidential business, product, or client information.",
            category = "Contracts",
            fields = listOf(
                TemplateField("disclosingParty", "Disclosing Party (Name / Company)", "e.g., Acme Tech LLC"),
                TemplateField("receivingParty", "Receiving Party (Name / Company)", "e.g., Jane Doe Consulting"),
                TemplateField("effectiveDate", "Effective Date", "e.g., January 15, 2026"),
                TemplateField("duration", "Confidentiality Period", "e.g., 2 years from termination"),
                TemplateField("purpose", "Purpose & Scope of Confidentiality", "e.g., Evaluating a software development partnership", isMultiline = true)
            )
        ),
        LegalTemplate(
            id = "rental",
            title = "Rental / Lease Agreement",
            subtitle = "Standard residential lease outlining rent, deposit, and obligations.",
            category = "Property",
            fields = listOf(
                TemplateField("landlord", "Landlord Name", "e.g., Robert Smith"),
                TemplateField("tenant", "Tenant Name", "e.g., Sara Ahmed"),
                TemplateField("propertyAddress", "Property Address", "e.g., 42 Oak Street, Apt 3B"),
                TemplateField("leaseTerm", "Start Date & Lease Duration", "e.g., Feb 1, 2026 for 12 months"),
                TemplateField("rentAndDeposit", "Monthly Rent, Due Date & Security Deposit", "e.g., $1,500/month due on 1st; $1,500 security deposit", isMultiline = true)
            )
        ),
        LegalTemplate(
            id = "demand_letter",
            title = "Formal Demand Letter",
            subtitle = "Request payment or remedy before escalating to formal legal action.",
            category = "Disputes",
            fields = listOf(
                TemplateField("senderName", "Your Name / Business", "e.g., Ali Khan"),
                TemplateField("recipientName", "Recipient Name / Business", "e.g., Metro Services Inc."),
                TemplateField("issueDate", "Date of Letter", "e.g., December 18, 2026"),
                TemplateField("amountOrAction", "Amount Owed or Action Demanded", "e.g., $2,400 unpaid invoice #1042 within 14 days"),
                TemplateField("facts", "Summary of Facts & Background", "e.g., Completed website redesign on Oct 10; invoice remains unpaid despite reminders.", isMultiline = true)
            )
        ),
        LegalTemplate(
            id = "freelance",
            title = "Freelance Services Contract",
            subtitle = "Define deliverables, payment milestones, and IP ownership.",
            category = "Employment",
            fields = listOf(
                TemplateField("clientName", "Client Name / Company", "e.g., Bright Studio"),
                TemplateField("freelancerName", "Freelancer / Contractor Name", "e.g., Muhammad Bilal"),
                TemplateField("startDate", "Effective Date & Timeline", "e.g., Jan 5, 2026 – Mar 5, 2026"),
                TemplateField("compensation", "Fee & Payment Schedule", "e.g., $3,000 total (50% upfront, 50% on delivery)"),
                TemplateField("deliverables", "Scope of Work & Deliverables", "e.g., Android app UI/UX design and Jetpack Compose implementation", isMultiline = true)
            )
        )
    )

    val glossaryTerms = listOf(
        GlossaryTerm("Affidavit", "Procedure", "A written statement of facts confirmed by oath or affirmation, used as evidence in court or administrative proceedings."),
        GlossaryTerm("Arbitration", "Disputes", "A private method of resolving disputes outside court where an impartial arbitrator hears both sides and issues a binding decision."),
        GlossaryTerm("Breach of Contract", "Contracts", "Failure by one party to fulfill any term or obligation of a legally binding agreement without a lawful excuse."),
        GlossaryTerm("Consideration", "Contracts", "Something of value (money, services, or a promise) exchanged between parties that makes a contract legally enforceable."),
        GlossaryTerm("Due Process", "Constitutional", "The legal requirement that the state must respect all legal rights owed to a person, including fair notice and an unbiased hearing."),
        GlossaryTerm("Fiduciary Duty", "Business", "A legal obligation to act in the best financial or personal interest of another party, such as a director to shareholders or lawyer to client."),
        GlossaryTerm("Force Majeure", "Contracts", "A contract clause excusing performance when extraordinary, unforeseeable events (natural disasters, war) prevent fulfillment."),
        GlossaryTerm("Indemnity", "Contracts", "A contractual obligation by one party to compensate the other for specified losses, damages, or legal liabilities."),
        GlossaryTerm("Injunction", "Procedure", "A court order requiring a party to do or refrain from doing a specific act."),
        GlossaryTerm("Jurisdiction", "General", "The official authority of a court or legal system to make legal decisions and enforce laws over a geographic area or subject matter."),
        GlossaryTerm("Liability", "General", "Legal responsibility for one's acts or omissions, which may require paying damages or fulfilling an obligation."),
        GlossaryTerm("Non-Disclosure Agreement", "Contracts", "A legally binding contract establishing a confidential relationship so sensitive information cannot be shared with unauthorized third parties."),
        GlossaryTerm("Power of Attorney", "Family & Estate", "A legal document granting one person (the agent) authority to act on behalf of another (the principal) in financial, legal, or medical matters."),
        GlossaryTerm("Statute of Limitations", "Procedure", "The maximum time period after an event within which legal proceedings may be initiated."),
        GlossaryTerm("Termination for Cause", "Employment", "Ending an employment or service contract due to serious misconduct or material breach by the other party."),
        GlossaryTerm("Warranty", "Consumer Rights", "A written guarantee from a seller or manufacturer promising to repair or replace a defective product within a specified time.")
    )
}
