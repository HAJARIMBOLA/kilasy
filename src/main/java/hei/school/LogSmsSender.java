package hei.school;

import org.springframework.stereotype.Component;

/**
 * Fournisseur SMS simule : le message part dans les logs.
 * Pour brancher un vrai fournisseur, il suffit de remplacer cette classe.
 */
@Component
public class LogSmsSender implements SmsSender {

    @Override
    public void send(String phone, String message) {
        System.out.println("[SMS] " + phone + " : " + message);
    }
}
