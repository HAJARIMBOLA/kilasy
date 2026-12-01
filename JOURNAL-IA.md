# Journal IA — Kilasy C3

Outil utilisé : DeepSeek V4.1 Flash Free (OpenCode), en ligne de commande.

## La demande

Certains exercices deviennent minutés : une durée en minutes, en plus ou à la place de
l'échéance. Le décompte démarre quand l'étudiant ouvre l'exercice, et une soumission après
la fin est refusée avec un message explicite (HTTP 422). Les exercices sans durée gardent le
comportement d'avant. Quand il y a aussi une échéance, la pénalité de retard continue de
s'appliquer. Le relevé doit afficher le temps utilisé par l'étudiant.

## Ce que l'IA a modifié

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

## Ce que j'ai gardé, corrigé, refusé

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

## Vérification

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
