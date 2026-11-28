package ma.projet.graph;

import ma.projet.graph.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.GraphQlTester;

@SpringBootTest
@AutoConfigureGraphQlTester
class GraphApplicationTests {
    @Autowired GraphQlTester graphql;
    @Autowired CompteRepository comptes;
    @Autowired TransactionRepository transactions;

    // Chaque test part d'une base vide, independamment des autres tests.
    @BeforeEach void clean() { transactions.deleteAll(); comptes.deleteAll(); }

    @Test void statistiquesSansComptesNiTransactions() {
        graphql.document("{ totalSolde { count sum average } transactionStats { count sumDepots sumRetraits } }")
                .execute().path("totalSolde.count").entity(Integer.class).isEqualTo(0)
                .path("totalSolde.sum").entity(Double.class).isEqualTo(0.0)
                .path("totalSolde.average").entity(Double.class).isEqualTo(0.0)
                .path("transactionStats.count").entity(Integer.class).isEqualTo(0)
                .path("transactionStats.sumDepots").entity(Double.class).isEqualTo(0.0)
                .path("transactionStats.sumRetraits").entity(Double.class).isEqualTo(0.0);
    }

    @Test void transactionPourCompteInexistant() {
        graphql.document("mutation { addTransaction(transaction: {compteId: 999999, montant: 100, type: DEPOT}) { id } }")
                .execute().errors().satisfy(errors -> org.assertj.core.api.Assertions.assertThat(errors)
                        .anySatisfy(error -> org.assertj.core.api.Assertions.assertThat(error.getMessage()).contains("Compte 999999 not found")));
        org.assertj.core.api.Assertions.assertThat(transactions.count()).isZero();
    }
    @Test void comptesTransactionsEtStatistiques() {
        graphql.document("{ totalSolde { count sum average } transactionStats { count sumDepots sumRetraits } }")
                .execute().path("totalSolde.count").entity(Integer.class).isEqualTo(0)
                .path("totalSolde.average").entity(Double.class).isEqualTo(0.0)
                .path("transactionStats.sumDepots").entity(Double.class).isEqualTo(0.0);
        String id = graphql.document("mutation { saveCompte(compte: {solde: 1500, dateCreation: \"2024/11/18\", type: COURANT}) { id dateCreation } }")
                .execute().path("saveCompte.dateCreation").entity(String.class).isEqualTo("2024-11-18")
                .path("saveCompte.id").entity(String.class).get();
        graphql.document("mutation($id: ID) { addTransaction(transaction: {compteId: $id, montant: 500, date: \"2024/11/18\", type: DEPOT}) { compte { solde } } }")
                .variable("id", id).execute().path("addTransaction.compte.solde").entity(Double.class).isEqualTo(2000.0);
        graphql.document("mutation($id: ID) { addTransaction(transaction: {compteId: $id, montant: 200, type: RETRAIT}) { compte { solde } } }")
                .variable("id", id).execute().path("addTransaction.compte.solde").entity(Double.class).isEqualTo(1800.0);
        graphql.document("query($id: ID) { compteById(id: $id) { id type } compteTransactions(id: $id) { id } allTransactions { id } totalSolde { count sum average } transactionStats { count sumDepots sumRetraits } }")
                .variable("id", id).execute().path("compteById.type").entity(String.class).isEqualTo("COURANT")
                .path("compteTransactions").entityList(Object.class).hasSize(2)
                .path("allTransactions").entityList(Object.class).hasSize(2)
                .path("totalSolde.sum").entity(Double.class).isEqualTo(1800.0)
                .path("transactionStats.sumDepots").entity(Double.class).isEqualTo(500.0)
                .path("transactionStats.sumRetraits").entity(Double.class).isEqualTo(200.0);
    }

    @Test void compteInexistant() {
        graphql.document("{ compteById(id: 999999) { id } }").execute().errors()
                .satisfy(errors -> org.assertj.core.api.Assertions.assertThat(errors.get(0).getMessage()).contains("not found"));
    }
}
