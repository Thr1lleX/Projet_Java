package simulation;

import membres.MembreCommunaute;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bilan énergétique immuable transmis au marché pour un instant de simulation. */
public final class BilanHoraire {

    private final LocalDateTime instant;
    private final Map<MembreCommunaute, BilanMembre> bilansParMembre;

    public BilanHoraire(LocalDateTime instant, Map<MembreCommunaute, BilanMembre> bilansParMembre) {
        if (instant == null) throw new IllegalArgumentException("Instant obligatoire");
        if (bilansParMembre == null) throw new IllegalArgumentException("Bilans des membres obligatoires");
        for (Map.Entry<MembreCommunaute, BilanMembre> entree : bilansParMembre.entrySet()) {
            if (entree.getKey() == null || entree.getValue() == null) {
                throw new IllegalArgumentException("Chaque membre doit avoir un bilan non nul");
            }
        }
        this.instant = instant;
        this.bilansParMembre = Collections.unmodifiableMap(new LinkedHashMap<>(bilansParMembre));
    }

    public LocalDateTime getInstant() { return instant; }

    /** Map ordonnée suivant l'ordre fourni à la construction, non modifiable. */
    public Map<MembreCommunaute, BilanMembre> getBilansParMembre() { return bilansParMembre; }
}
