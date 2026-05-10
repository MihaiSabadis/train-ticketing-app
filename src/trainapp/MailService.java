package trainapp;

public class MailService {

    public void send(String to, String subject, String body) {
        System.out.println();
        System.out.println("========== EMAIL ==========");
        System.out.println("To: " + to);
        System.out.println("Subject: " + subject);
        System.out.println("---");
        System.out.println(body);
        System.out.println("===========================");
    }
}
