package ma.projet.graph.controllers;

import ma.projet.graph.entities.*;
import ma.projet.graph.repositories.*;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@Controller
public class CompteControllerGraphQL {
    private final CompteRepository comptes;
    private final TransactionRepository transactions;

    public CompteControllerGraphQL(CompteRepository comptes, TransactionRepository transactions) {
        this.comptes = comptes;
        this.transactions = transactions;
    }

    public record CompteRequest(Double solde, String dateCreation, TypeCompte type) {}
    public record TransactionRequest(Long compteId, Double montant, String date, TypeTransaction type) {}

    @QueryMapping
    public List<Compte> allComptes() { return comptes.findAll(); }

    @QueryMapping
    public Compte compteById(@Argument Long id) {
        return comptes.findById(id).orElseThrow(() -> new IllegalArgumentException("Compte " + id + " not found"));
    }

    @MutationMapping
    public Compte saveCompte(@Argument CompteRequest compte) {
        if (compte == null || compte.solde() == null || compte.type() == null || !Double.isFinite(compte.solde())) {
            throw new IllegalArgumentException("Le solde et le type du compte sont obligatoires");
        }
        return comptes.save(new Compte(null, compte.solde(), parseDate(compte.dateCreation()), compte.type()));
    }

    @QueryMapping
    public Map<String, Object> totalSolde() {
        long count = comptes.count();
        double sum = comptes.sumSoldes();
        // Sans compte, la moyenne vaut zero pour eviter une division par zero.
        return Map.of("count", count, "sum", sum, "average", count == 0 ? 0.0 : sum / count);
    }

    @MutationMapping
    @Transactional
    public Transaction addTransaction(@Argument("transaction") TransactionRequest request) {
        if (request == null || request.compteId() == null || request.montant() == null ||
                !Double.isFinite(request.montant()) || request.montant() <= 0 || request.type() == null) {
            throw new IllegalArgumentException("Un compte, un montant positif et un type sont obligatoires");
        }
        // Le verrou evite que deux transactions simultanees ecrasent le solde.
        Compte compte = comptes.findForUpdate(request.compteId())
                .orElseThrow(() -> new IllegalArgumentException("Compte " + request.compteId() + " not found"));
        Transaction transaction = new Transaction();
        transaction.setMontant(request.montant());
        transaction.setDate(parseDate(request.date()));
        transaction.setType(request.type());
        transaction.setCompte(compte);
        // Le depot augmente le solde ; le retrait le diminue.
        compte.setSolde(compte.getSolde() + (request.type() == TypeTransaction.DEPOT ? request.montant() : -request.montant()));
        return transactions.save(transaction);
    }

    @QueryMapping
    public List<Transaction> compteTransactions(@Argument Long id) {
        return transactions.findByCompte(compteById(id));
    }

    @QueryMapping
    public List<Transaction> allTransactions() { return transactions.findAll(); }

    @QueryMapping
    public Map<String, Object> transactionStats() {
        return Map.of("count", transactions.count(), "sumDepots", transactions.sumByType(TypeTransaction.DEPOT),
                "sumRetraits", transactions.sumByType(TypeTransaction.RETRAIT));
    }

    private LocalDate parseDate(String value) {
        // Les deux formats de date utilises dans l'enonce sont acceptes.
        if (value == null || value.isBlank()) return LocalDate.now();
        try { return LocalDate.parse(value.replace('/', '-')); }
        catch (DateTimeParseException ex) { throw new IllegalArgumentException("Date invalide : utilisez AAAA-MM-JJ ou AAAA/MM/JJ"); }
    }
}
