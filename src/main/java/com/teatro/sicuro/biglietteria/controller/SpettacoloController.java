package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.ReplicaFormDTO;
import com.teatro.sicuro.biglietteria.model.SpettacoloFormDTO;
import com.teatro.sicuro.biglietteria.repository.SettoreRepository;
import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
import com.teatro.sicuro.biglietteria.service.AdminService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/spettacoli") // Questo controller gestisce la risorsa /spettacoli
public class SpettacoloController {

    private final AdminService adminService;
    private final SettoreRepository settoreRepository;
    private final SpettacoloRepository spettacoloRepository;

    public SpettacoloController(AdminService adminService, SettoreRepository settoreRepository, SpettacoloRepository spettacoloRepository) {
        this.adminService = adminService;
        this.settoreRepository = settoreRepository;
        this.spettacoloRepository = spettacoloRepository;
    }

    // --- GESTIONE SPETTACOLI ---

    @GetMapping("/nuovo")
    public String nuovoSpettacoloForm(Model model) {
        if (!model.containsAttribute("spettacoloForm")) {
            model.addAttribute("spettacoloForm", new SpettacoloFormDTO());
        }
        model.addAttribute("tuttiSettori", settoreRepository.findAll());
        return "form-spettacolo";
    }

    @PostMapping
    public String salvaSpettacolo(@ModelAttribute("spettacoloForm") SpettacoloFormDTO spettacoloForm,
                                  RedirectAttributes redirectAttributes) {
        try {
            PrivilegedAudit.run(PrivilegedAudit.Action.CREA_SPETTACOLO,
                    () -> adminService.creaSpettacolo(spettacoloForm));
            redirectAttributes.addFlashAttribute("successMessage", "Spettacolo creato con successo!");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("spettacoloForm", spettacoloForm);
            return "redirect:/spettacoli/nuovo";
        }
        // Reindirizza alla dashboard dell'admin, che è il punto di partenza per queste operazioni
        return "redirect:/admin_dashboard";
    }

    // --- GESTIONE REPLICHE ---

    @GetMapping("/{spettacoloId}/repliche/nuova")
    public String aggiungiReplicaForm(@PathVariable Long spettacoloId, Model model) {
        model.addAttribute("spettacolo", spettacoloRepository.findById(spettacoloId)
            .orElseThrow(() -> new RuntimeException("Spettacolo non trovato")));
        model.addAttribute("replicaForm", new ReplicaFormDTO());
        model.addAttribute("tuttiSettori", settoreRepository.findAll());
        return "form-replica";
    }

    @PostMapping("/{spettacoloId}/repliche")
    public String salvaReplica(@PathVariable Long spettacoloId,
                               @ModelAttribute("replicaForm") ReplicaFormDTO replicaForm,
                               RedirectAttributes redirectAttributes) {
        try {
            PrivilegedAudit.run(PrivilegedAudit.Action.AGGIUNGI_REPLICA,
                    () -> adminService.aggiungiReplica(spettacoloId, replicaForm));
            redirectAttributes.addFlashAttribute("successMessage", "Replica aggiunta con successo!");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/spettacoli/" + spettacoloId + "/repliche/nuova";
        }
        return "redirect:/admin_dashboard";
    }
}
