package hei.school;

/**
 * Canal d'envoi des SMS. La note ne connait que cette interface : changer de
 * fournisseur (reel, simule, autre) ne demande pas de toucher a la notation.
 */
public interface SmsSender {

    void send(String phone, String message);
}
