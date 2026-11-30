# Journal IA — Kilasy C1

Outil utilisé : DeepSeek V4.1 Flash Free (OpenCode), en ligne de commande.

## La demande

Le client veut une pénalité de retard : -10 % de la note par jour entamé, plafond à -50 %.
La note doit être la même dans la correction, dans le relevé et dans l'export CSV, et elle
ne doit jamais être négative.

## Ce que l'IA a modifié

Trois fichiers, aucun fichier de code créé :

- `SubmissionController.java` : la note dans le détail d'une soumission et dans la réponse
  à la correction, plus l'email.
- `GradeReport.java` : la note dans le relevé de notes.
- `CsvExport.java` : la note dans l'export CSV.

Dans chacun, elle a ajouté un calcul des jours de retard et une méthode `gradeOutOf20`.
C'est la même méthode recopiée à l'identique dans les trois fichiers : la consigne du module
interdit de réorganiser le code, donc on garde la duplication pour l'instant.

## Ce que j'ai corrigé derrière

L'export tronquait au lieu d'arrondir (`Math.floor`), donc 13,8 s'affichait 13,7. Je l'ai
fait passer sur le même arrondi que les deux autres, sinon le critère « même note partout »
n'était pas tenu.

J'ai aussi refusé la classe `Grades` séparée que proposait l'IA, toujours à cause de la
consigne de ne pas réorganiser.

Je n'ai pas écrit ces calculs moi-même, l'IA les a proposés, je les ai relus et testés.

## Vérification

- Note brute de 16 : à l'heure 16, 1 jour 14,4, 3 jours 11,2, 8 jours 8,0.
- Relevé et export CSV comparés pour les 6 étudiants : aucune différence.
- Email reçu dans Mailpit avec la note déjà pénalisée.
