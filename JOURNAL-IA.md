# Journal IA — Kilasy (C1, C2, C3)

Outil utilisé : DeepSeek V4.1 Flash Free (OpenCode), en ligne de commande.

---

## Changement 1 — Pénalité de retard

### La demande

Le client veut une pénalité de retard : -10 % de la note par jour entamé, plafond à -50 %.
La note doit être la même dans la correction, dans le relevé et dans l'export CSV, et elle
ne doit jamais être négative.

### Ce que l'IA a modifié

Trois fichiers, aucun fichier de code créé :

- `SubmissionController.java` : la note dans le détail d'une soumission et dans la réponse
  à la correction, plus l'email.
- `GradeReport.java` : la note dans le relevé de notes.
- `CsvExport.java` : la note dans l'export CSV.

Dans chacun, elle a ajouté un calcul des jours de retard et une méthode `gradeOutOf20`.
C'est la même méthode recopiée à l'identique dans les trois fichiers : la consigne du module
interdit de réorganiser le code, donc on garde la duplication pour l'instant.

### Ce que j'ai corrigé derrière

L'export tronquait au lieu d'arrondir (`Math.floor`), donc 13,8 s'affichait 13,7. Je l'ai
fait passer sur le même arrondi que les deux autres, sinon le critère « même note partout »
n'était pas tenu.

J'ai aussi refusé la classe `Grades` séparée que proposait l'IA, toujours à cause de la
consigne de ne pas réorganiser.

Je n'ai pas écrit ces calculs moi-même, l'IA les a proposés, je les ai relus et testés.

### Vérification

- Note brute de 16 : à l'heure 16, 1 jour 14,4, 3 jours 11,2, 8 jours 8,0.
- Relevé et export CSV comparés pour les 6 étudiants : aucune différence.
- Email reçu dans Mailpit avec la note déjà pénalisée.

---

## Changement 2 — Notification par SMS

### La demande

En plus de l'email, l'étudiant doit recevoir un SMS sur le numéro de son profil. Le
fournisseur n'est pas encore choisi, donc on le simule avec une ligne dans les logs. Si
l'envoi du SMS échoue, la note doit rester publiée. Et changer de fournisseur plus tard ne
doit pas obliger à toucher au code de la notation.

### Ce que l'IA a modifié

Trois fichiers :

- `SmsSender.java` (nouveau) : une interface avec une seule méthode `send(phone, message)`.
- `LogSmsSender.java` (nouveau) : la version simulée, qui écrit `[SMS] …` dans la console.
- `SubmissionController.java` : l'appel au SMS après l'email, avec le numéro et la note
  déjà pénalisée.

### Ce que j'ai gardé, corrigé, refusé

Gardé l'interface. L'IA proposait de construire le message SMS directement dans `grade()`,
au même endroit que le mail. Je l'ai laissée appeler `SmsSender` : comme ça, changer de
fournisseur revient à changer une classe, pas la notation.

Corrigé l'échec. L'appel est dans un `try/catch` qui loggue seulement l'erreur. Sans ça, une
panne du fournisseur remontait en 500 après l'enregistrement de la note, et l'API disait
« échec » alors que la note était publiée.

Refusé la classe `Grades` que l'IA reproposait pour mutualiser le calcul de C1, parce que la
consigne du module interdit de réorganiser.

### Part de l'IA

L'IA a écrit la première version des trois fichiers. Le choix de l'interface, le refus de la
classe `Grades`, la correction de l'échec SMS et les tests viennent de moi. Je ne mets pas de
pourcentage : ce journal décrit qui a fait quoi, pas un ratio.

### Vérification

- Cas normal : `PUT /submissions/5/grade`, 200, email dans Mailpit, et dans les logs
  `[SMS] +261 34 00 000 06 : Votre note pour « Tri à bulles » est disponible : 15,0/20.`
- Panne simulée : exception levée dans `LogSmsSender`, puis notation de la soumission 12.
  200, note 15,0 toujours en base et dans le relevé, email envoyé, et le log
  `[SMS] echec de l'envoi a +261 34 00 000 06 : panne simulee du fournisseur`. Ensuite j'ai
  remis le code normal.
- Les accents s'affichent mal dans la console Windows, c'est l'encodage du terminal, pas le
  texte envoyé.

---

## Changement 3 — Exercices minutés

### La demande

Certains exercices deviennent minutés : une durée en minutes, en plus ou à la place de
l'échéance. Le décompte démarre quand l'étudiant ouvre l'exercice, et une soumission après
la fin est refusée avec un message explicite (HTTP 422). Les exercices sans durée gardent le
comportement d'avant. Quand il y a aussi une échéance, la pénalité de retard continue de
s'appliquer. Le relevé doit afficher le temps utilisé par l'étudiant.

### Ce que l'IA a modifié

Sept fichiers :

- `schema.sql` : colonne `duration_minutes`, échéance devenue facultative, table
  `exercise_start` (exercice, étudiant, date de départ).
- `data.sql` : un exercice minuté avec échéance (Pile et file, 60 min) et un sans échéance
  (FizzBuzz, 45 min), plus des départs de démonstration.
- `Exercise.java` : champ `durationMinutes`.
- `ExerciseController.java` : la durée est lue, renvoyée, et acceptée à la création. Un
  exercice peut avoir une durée seule, une échéance seule, ou les deux.
- `SubmissionController.java` : le point d'entrée `POST /exercises/{id}/start`, le refus en
  422 quand la durée est écoulée, et le cas de l'échéance vide.
- `GradeReport.java` : `durationMinutes`, `startedAt` et `timeUsedMinutes` dans le relevé,
  et échéance vide gérée.
- `CsvExport.java` : échéance vide gérée pour ne pas planter.

### Ce que j'ai gardé, corrigé, refusé

Gardé : une table `exercise_start` séparée. L'IA proposait de mettre l'heure de départ dans
`submission`, mais la soumission n'existe pas encore quand l'étudiant ouvre l'exercice.

Gardé : le premier départ ne se réinitialise pas. Rappeler `/start` renvoie la même heure,
sinon l'étudiant pourrait relancer le chrono à volonté.

Corrigé : le calcul de la note et l'export supposaient une échéance toujours présente. Avec
un exercice sans échéance, ils plantaient. Ils acceptent maintenant `deadline = null` et
n'appliquent alors aucune pénalité.

Refusé : toucher à la formule de C1. Pour un exercice qui a une durée et une échéance, la
pénalité reste calculée sur l'échéance ; la durée ne sert qu'à refuser une soumission trop
tardive.

### Vérification

- `POST /exercises/5/start` pour Alice : 200, début et fin renvoyés.
- Soumission juste après : 201. Relevé d'Alice : FizzBuzz, 45 min, 0 minute utilisée.
- Départ reculé de 50 minutes pour Clara, puis soumission : **422**
  `Délai dépassé : la durée de 45 minutes est écoulée (50 minutes utilisées)`.
- Pile et file (60 min + échéance 14/11) pour David : soumission acceptée mais en retard,
  10/10 donne **10,0/20** (pénalité de C1 toujours appliquée).
- Tri à bulles, sans durée : soumission directe acceptée, comme avant.
- Création : durée seule 201, échéance seule 201, aucune des deux 400.
- Relevé : `timeUsedMinutes` = 30 pour Alice sur Pile et file. Export CSV identique au
  relevé pour les mêmes lignes.
