package com.nexvora.mailai.domain

/** Built-in templates. Placeholders in [square brackets] are for the user (or AI drafting) to fill. */
object Templates {
  val categories =
    listOf(
      "Job Application", "Leave Application", "Meeting Request", "Meeting Follow-up", "Thank You",
      "Apology", "Business Inquiry", "Internship Application", "Project Update", "Customer Support",
      "School and College", "General Communication",
    )

  val all: List<EmailTemplate> =
    listOf(
      EmailTemplate(
        "job1", "Job Application", "Apply for a position", "Application for [Job Title]",
        "Dear [Hiring Manager],\n\nI am writing to apply for the [Job Title] position at [Company]. I have [X] years of experience in [field] and have worked on [relevant achievement].\n\nI have attached my resume and would welcome the chance to discuss how I can contribute to your team.\n\nThank you for your time and consideration.\n\nSincerely,\n[Your Name]",
      ),
      EmailTemplate(
        "leave1", "Leave Application", "Request leave", "Leave Application Request",
        "Dear Sir/Madam,\n\nI am writing to request leave from [start date] to [end date] due to [reason]. I will complete my pending work before leaving and can be reached for urgent matters.\n\nI would be grateful if you could approve my request.\n\nBest regards,\n[Your Name]",
      ),
      EmailTemplate(
        "meet1", "Meeting Request", "Request a meeting", "Meeting Request: [Topic]",
        "Hello [Name],\n\nI would like to schedule a meeting to discuss [topic]. Would [date/time] or [alternative] work for you? The meeting should take about [duration].\n\nPlease let me know what suits you best.\n\nKind regards,\n[Your Name]",
      ),
      EmailTemplate(
        "follow1", "Meeting Follow-up", "After a meeting", "Follow-up: [Meeting Topic]",
        "Hello [Name],\n\nThank you for meeting with me on [date]. To summarize, we agreed to: [point 1], [point 2].\n\nNext steps: [owner] will [action] by [date].\n\nPlease tell me if I missed anything.\n\nBest regards,\n[Your Name]",
      ),
      EmailTemplate(
        "thanks1", "Thank You", "Say thank you", "Thank You",
        "Dear [Name],\n\nThank you very much for [what they did]. It meant a lot to me and made a real difference.\n\nI truly appreciate your [support/time/help].\n\nWarm regards,\n[Your Name]",
      ),
      EmailTemplate(
        "apology1", "Apology", "Apologize", "My Apologies",
        "Dear [Name],\n\nI sincerely apologize for [what happened]. I understand the inconvenience it caused, and I take responsibility.\n\nTo make it right, I will [action]. It will not happen again.\n\nThank you for your understanding.\n\nSincerely,\n[Your Name]",
      ),
      EmailTemplate(
        "biz1", "Business Inquiry", "Ask about a product or service", "Inquiry about [Product/Service]",
        "Dear [Company/Name],\n\nI am interested in [product/service] and would like more information about pricing, availability and terms. My requirements are: [requirements].\n\nCould you please send details or suggest a time to talk?\n\nThank you,\n[Your Name]",
      ),
      EmailTemplate(
        "intern1", "Internship Application", "Apply for an internship", "Internship Application: [Role]",
        "Dear [Hiring Manager],\n\nI am a [year/degree] student at [university] and I am interested in the [Role] internship at [Company]. I have experience with [skills/projects] and I am eager to learn.\n\nMy resume is attached. Thank you for considering my application.\n\nSincerely,\n[Your Name]",
      ),
      EmailTemplate(
        "proj1", "Project Update", "Share progress", "Project Update: [Project Name]",
        "Hello [Team/Name],\n\nHere is the update for [Project Name] as of [date].\n\nCompleted: [items]\nIn progress: [items]\nBlockers: [items or none]\nNext steps: [items] by [date]\n\nPlease share any questions.\n\nBest regards,\n[Your Name]",
      ),
      EmailTemplate(
        "support1", "Customer Support", "Contact support", "Support Request: [Issue]",
        "Dear Support Team,\n\nI am facing an issue with [product/service]: [describe the problem]. It started on [date]. My order/account reference is [reference].\n\nI have already tried [steps]. Could you please help resolve this?\n\nThank you,\n[Your Name]",
      ),
      EmailTemplate(
        "school1", "School and College", "Write to a teacher or office", "Request regarding [Subject/Matter]",
        "Dear [Professor/Sir/Madam],\n\nI am [Name], a student of [class/department], roll number [roll]. I am writing regarding [request, for example an extension, absence or clarification].\n\nI would be grateful for your guidance on this.\n\nThank you,\n[Your Name]",
      ),
      EmailTemplate(
        "gen1", "General Communication", "General message", "[Subject]",
        "Hello [Name],\n\nI hope you are well. I am writing to [purpose].\n\n[Main message]\n\nPlease let me know if you have any questions.\n\nBest regards,\n[Your Name]",
      ),
    )
}
