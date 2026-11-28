# TP GraphQL - Banque

Application Spring Boot 3.5, Java 17+, Spring GraphQL, JPA et H2 en mémoire.

## Démarrage

Installer un JDK 17 ou supérieur et Maven, puis lancer :

```bash
mvn spring-boot:run
```

Si plusieurs JDK sont installés, vérifier que `mvn -version` indique bien Java 17 ou supérieur. GraphiQL : http://localhost:8082/graphiql. Console H2 : http://localhost:8082/h2-console (JDBC URL `jdbc:h2:mem:banque`, utilisateur `sa`, mot de passe vide). Les données disparaissent au redémarrage ; la base démarre vide.

## Exemples GraphiQL

```graphql
mutation {
  saveCompte(compte: {solde: 1500, dateCreation: "2024-11-18", type: COURANT}) {
    id solde dateCreation type
  }
}
```

```graphql
query { allComptes { id solde dateCreation type } totalSolde { count sum average } }
```

```graphql
query($id: ID) { compteById(id: $id) { id solde type } }
```

Variables : `{"id": 1}` (adapter l'identifiant à celui créé).

```graphql
mutation {
  addTransaction(transaction: {compteId: 1, montant: 500, date: "2024/11/18", type: DEPOT}) {
    id montant date type compte { id solde }
  }
}
```

```graphql
query {
  compteTransactions(id: 1) { id montant date type }
  allTransactions { id montant type compte { id } }
  transactionStats { count sumDepots sumRetraits }
}
```

Les dates acceptent `AAAA-MM-JJ` et `AAAA/MM/JJ` ; une date omise prend la date du jour. Un dépôt augmente le solde, un retrait le diminue. Le schéma du TP ne fournit pas d'identifiant dans `CompteRequest` : `saveCompte` crée donc un compte, sans modifier un compte existant. L'exemple ne bloque pas les retraits qui rendent le solde négatif.

Tests : `mvn test`.
