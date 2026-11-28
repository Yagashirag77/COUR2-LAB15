package ma.projet.graph.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "transactions")
@Getter @Setter @NoArgsConstructor
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private double montant;
    private LocalDate date;
    @Enumerated(EnumType.STRING)
    private TypeTransaction type;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    private Compte compte;
}
