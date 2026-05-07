package com.springboot.online_exam_portal.email;

/**
 * Reusable inlined-CSS HTML email templates.
 * Keeping them here (not in resources/) so the app stays self-contained
 * and the templates don't depend on any template engine.
 */
public final class EmailTemplates {

    private EmailTemplates() {}

    private static final String GREEN = "#04AA6D";
    private static final String GREEN_DARK = "#038a58";
    private static final String GREEN_LIGHT = "#e6f7f1";
    private static final String RED = "#dc2626";

    private static String shell(String headerColor, String title, String innerHtml) {
        return "<!DOCTYPE html><html><body style=\"margin:0;padding:0;background:#f4f6f9;font-family:Arial,Helvetica,sans-serif;\">" +
                "<table align=\"center\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"max-width:560px;margin:32px auto;background:#fff;border-radius:14px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,0.06);\">" +
                "<tr><td style=\"background:" + headerColor + ";padding:22px 28px;color:#fff;\">" +
                "<div style=\"font-size:14px;letter-spacing:0.18em;text-transform:uppercase;opacity:0.85;margin-bottom:4px;\">ExamPortal</div>" +
                "<div style=\"font-size:22px;font-weight:700;\">" + title + "</div>" +
                "</td></tr>" +
                "<tr><td style=\"padding:28px;color:#222;font-size:15px;line-height:1.65;\">" +
                innerHtml +
                "</td></tr>" +
                "<tr><td style=\"padding:18px 28px;background:#fafbfc;color:#888;font-size:12px;text-align:center;\">" +
                "This is an automated message from ExamPortal. Please do not reply." +
                "</td></tr>" +
                "</table></body></html>";
    }

    public static String enrollment(String studentName, String examTitle, String examDate, String examTime, int durationMinutes, String frontendUrl) {
        String body =
                "<p>Hi <strong>" + e(studentName) + "</strong>,</p>" +
                "<p>You have successfully enrolled in an exam. The details are below:</p>" +
                "<table cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"margin:18px 0;border:1px solid #e5e7eb;border-radius:10px;overflow:hidden;\">" +
                row("Exam", e(examTitle)) +
                row("Date", e(examDate)) +
                row("Time", e(examTime)) +
                row("Duration", durationMinutes + " minutes") +
                "</table>" +
                "<p>Make sure to log in before the start time. Best of luck!</p>" +
                "<p style=\"margin-top:24px;\"><a href=\"" + frontendUrl + "/student/exams\" style=\"background:" + GREEN + ";color:#fff;padding:11px 22px;border-radius:8px;text-decoration:none;font-weight:600;display:inline-block;\">Open ExamPortal</a></p>";
        return shell(GREEN, "Exam Enrollment Confirmed", body);
    }

    public static String examCompleted(String studentName, String examTitle, Number score, String grade, String status, String frontendUrl) {
        boolean pass = "PASSED".equalsIgnoreCase(String.valueOf(status));
        String accent = pass ? GREEN : RED;
        String body =
                "<p>Hi <strong>" + e(studentName) + "</strong>,</p>" +
                "<p>Your exam <strong>" + e(examTitle) + "</strong> has been submitted and evaluated.</p>" +
                "<table cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"margin:18px 0;border:1px solid #e5e7eb;border-radius:10px;overflow:hidden;\">" +
                row("Score", String.valueOf(score)) +
                row("Grade", e(String.valueOf(grade))) +
                row("Status", "<span style=\"color:" + accent + ";font-weight:700;\">" + e(String.valueOf(status)) + "</span>") +
                "</table>" +
                "<p>You can view a detailed breakdown of every question, download your certificate, and request a review from your results page.</p>" +
                "<p style=\"margin-top:24px;\"><a href=\"" + frontendUrl + "/student/results\" style=\"background:" + GREEN + ";color:#fff;padding:11px 22px;border-radius:8px;text-decoration:none;font-weight:600;display:inline-block;\">View Results</a></p>";
        return shell(accent, "Exam Submitted — Results Ready", body);
    }

    public static String reviewRequestedForStaff(String studentName, String examTitle, Number currentScore, String currentGrade, String reason, String frontendUrl, String role) {
        String dashLink = "ADMIN".equalsIgnoreCase(role) ? "/admin/review-requests" : "/teacher/review-requests";
        String body =
                "<p>Hi,</p>" +
                "<p><strong>" + e(studentName) + "</strong> has raised a review request and is waiting for re-evaluation.</p>" +
                "<table cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"margin:18px 0;border:1px solid #e5e7eb;border-radius:10px;overflow:hidden;\">" +
                row("Exam", e(examTitle)) +
                row("Current Score", String.valueOf(currentScore)) +
                row("Current Grade", e(String.valueOf(currentGrade))) +
                "</table>" +
                "<div style=\"background:#fff7ed;border:1px solid #fed7aa;border-radius:10px;padding:14px;margin:14px 0;\">" +
                "<div style=\"font-size:11px;letter-spacing:0.08em;text-transform:uppercase;color:#92400e;font-weight:700;margin-bottom:6px;\">Student's Reason</div>" +
                "<div style=\"color:#7c2d12;\">" + e(reason) + "</div></div>" +
                "<p style=\"margin-top:24px;\"><a href=\"" + frontendUrl + dashLink + "\" style=\"background:" + GREEN + ";color:#fff;padding:11px 22px;border-radius:8px;text-decoration:none;font-weight:600;display:inline-block;\">Review Request</a></p>";
        return shell(GREEN_DARK, "New Review Request", body);
    }

    public static String reviewSubmittedToStudent(String studentName, String examTitle, String reason, String frontendUrl) {
        String body =
                "<p>Hi <strong>" + e(studentName) + "</strong>,</p>" +
                "<p>Your review request for <strong>" + e(examTitle) + "</strong> has been submitted and is awaiting teacher response. We'll email you as soon as it's resolved.</p>" +
                "<div style=\"background:" + GREEN_LIGHT + ";border-radius:10px;padding:14px;margin:14px 0;\">" +
                "<div style=\"font-size:11px;letter-spacing:0.08em;text-transform:uppercase;color:#065f46;font-weight:700;margin-bottom:6px;\">Your Submitted Reason</div>" +
                "<div style=\"color:#064e3b;\">" + e(reason) + "</div></div>" +
                "<p style=\"margin-top:24px;\"><a href=\"" + frontendUrl + "/student/results\" style=\"background:" + GREEN + ";color:#fff;padding:11px 22px;border-radius:8px;text-decoration:none;font-weight:600;display:inline-block;\">View My Results</a></p>";
        return shell(GREEN, "Review Request Submitted", body);
    }

    public static String reviewResolved(String recipientName, String examTitle, String studentName,
                                        Number oldScore, Number newScore, String oldGrade, String newGrade,
                                        String response, String frontendUrl, String dashboardPath) {
        String body =
                "<p>Hi <strong>" + e(recipientName) + "</strong>,</p>" +
                "<p>The review request" + (studentName != null ? " from <strong>" + e(studentName) + "</strong>" : "") +
                " for <strong>" + e(examTitle) + "</strong> has been resolved.</p>" +
                "<table cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"margin:18px 0;border:1px solid #e5e7eb;border-radius:10px;overflow:hidden;\">" +
                row("Score", oldScore + " &rarr; <span style=\"color:" + GREEN + ";font-weight:700;\">" + newScore + "</span>") +
                row("Grade", e(String.valueOf(oldGrade)) + " &rarr; <span style=\"color:" + GREEN + ";font-weight:700;\">" + e(String.valueOf(newGrade)) + "</span>") +
                "</table>" +
                "<div style=\"background:" + GREEN_LIGHT + ";border-radius:10px;padding:14px;margin:14px 0;\">" +
                "<div style=\"font-size:11px;letter-spacing:0.08em;text-transform:uppercase;color:#065f46;font-weight:700;margin-bottom:6px;\">Teacher's Response</div>" +
                "<div style=\"color:#064e3b;\">" + e(response) + "</div></div>" +
                "<p style=\"margin-top:24px;\"><a href=\"" + frontendUrl + dashboardPath + "\" style=\"background:" + GREEN + ";color:#fff;padding:11px 22px;border-radius:8px;text-decoration:none;font-weight:600;display:inline-block;\">Open ExamPortal</a></p>";
        return shell(GREEN, "Review Request Resolved", body);
    }

    private static String row(String label, String value) {
        return "<tr><td style=\"padding:10px 14px;border-bottom:1px solid #eee;color:#666;font-size:13px;width:120px;\">" + label + "</td>" +
                "<td style=\"padding:10px 14px;border-bottom:1px solid #eee;color:#222;font-weight:600;\">" + value + "</td></tr>";
    }

    private static String e(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
