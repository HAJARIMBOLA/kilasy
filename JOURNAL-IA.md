# Journal IA — Kilasy C2

Outil utilisé : DeepSeek V4.1 Flash Free (OpenCode), en ligne de commande.

## La demande

En plus de l'email, l'étudiant doit recevoir un SMS sur le numéro de son profil. Le
fournisseur n'est pas encore choisi, donc on le simule avec une ligne dans les logs. Si
l'envoi du SMS échoue, la note doit rester publiée. Et changer de fournisseur plus tard ne
doit pas obliger à toucher au code de la notation.

## Ce que l'IA a modifié

Trois fichiers :

- `SmsSender.java` (nouveau) : une interface avec une seule méthode `send(phone, message)`.
- `LogSmsSender.java` (nouveau) : la version simulée, qui écrit `[SMS] …` dans la console.
- `SubmissionController.java` : l'appel au SMS après l'email, avec le numéro et la note
  déjà pénalisée.

## Ce que j'ai gardé, corrigé, refusé

Gardé l'interface. L'IA proposait de construire le message SMS directement dans `grade()`,
au même endroit que le mail. Je l'ai laissée appeler `SmsSender` : comme ça, changer de
fournisseur revient à changer une classe, pas la notation.

Corrigé l'échec. L'appel est dans un `try/catch` qui loggue seulement l'erreur. Sans ça, une
panne du fournisseur remontait en 500 après l'enregistrement de la note, et l'API disait
« échec » alors que la note était publiée.

Refusé la classe `Grades` que l'IA reproposait pour mutualiser le calcul de C1, parce que la
consigne du module interdit de réorganiser.

## Part de l'IA

L'IA a écrit la première version des trois fichiers. Le choix de l'interface, le refus de la
classe `Grades`, la correction de l'échec SMS et les tests viennent de moi. Je ne mets pas de
pourcentage : ce journal décrit qui a fait quoi, pas un ratio.

## Vérification

- Cas normal : `PUT /submissions/5/grade`, 200, email dans Mailpit, et dans les logs
  `[SMS] +261 34 00 000 06 : Votre note pour « Tri à bulles » est disponible : 15,0/20.`
- Panne simulée : exception levée dans `LogSmsSender`, puis notation de la soumission 12.
  200, note 15,0 toujours en base et dans le relevé, email envoyé, et le log
  `[SMS] echec de l'envoi a +261 34 00 000 06 : panne simulee du fournisseur`. Ensuite j'ai
  remis le code normal.
- Les accents s'affichent mal dans la console Windows, c'est l'encodage du terminal, pas le
  texte envoyé.
