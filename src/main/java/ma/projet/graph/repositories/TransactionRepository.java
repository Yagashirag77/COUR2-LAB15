package ma.projet.graph.repositories;

import ma.projet.graph.entities.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByCompte(Compte compte);
    @Query("select coalesce(sum(t.montant), 0) from Transaction t where t.type = :type")
    double sumByType(TypeTransaction type);
}
