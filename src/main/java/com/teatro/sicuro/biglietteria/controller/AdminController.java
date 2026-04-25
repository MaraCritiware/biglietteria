package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.ReplicaFormDTO;
import com.teatro.sicuro.biglietteria.model.SpettacoloFormDTO;
import com.teatro.sicuro.biglietteria.repository.SettoreRepository;
import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
import com.teatro.sicuro.biglietteria.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('admin')")
public class AdminController {

    private final AdminService adminService;
    private final SettoreRepository settoreRepository;
    private final SpettacoloRepository spettacoloRepository;

    public AdminController(AdminService adminService, SettoreRepository settoreRepository, SpettacoloRepository spettacoloRepository) {
        this.adminService = adminService;
        this.settoreRepository = settoreRepository;
        this.spettacoloRepository = spettacoloRepository;
    }

    @GetMapping("/dashboard")
    public String adminDashboard(Model model) {
        model.addAttribute("spettacoli", spettacoloRepository.findAll());
        return "dashboard";
    }

    @GetMapping("/spettacolo/nuovo")
    public String nuovoSpettacoloForm(Model model) {
        if (!model.containsAttribute("spettacoloForm")) {
            model.addAttribute("spettacoloForm", new SpettacoloFormDTO());
        }
        model.addAttribute("tuttiSettori", settoreRepository.findAll());
        return "form-spettacolo";
    }

    @PostMapping("/spettacolo/salva")
    public String salvaSpettacolo(@ModelAttribute("spettacoloForm") SpettacoloFormDTO spettacoloForm,
                                  RedirectAttributes redirectAttributes) {
        try {
            adminService.creaSpettacolo(spettacoloForm);
            redirectAttributes.addFlashAttribute("successMessage", "Spettacolo creato con successo!");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("spettacoloForm", spettacoloForm);
            return "redirect:/admin/spettacolo/nuovo";
        }
        return "redirect:/admin/dashboard";
    }

    // --- NUOVI ENDPOINT PER AGGIUNGERE REPLICA ---

    @GetMapping("/spettacolo/{spettacoloId}/aggiungi-replica")
    public String aggiungiReplicaForm(@PathVariable Long spettacoloId, Model model) {
        model.addAttribute("spettacolo", spettacoloRepository.findById(spettacoloId)
            .orElseThrow(() -> new RuntimeException("Spettacolo non trovato")));
        model.addAttribute("replicaForm", new ReplicaFormDTO());
        model.addAttribute("tuttiSettori", settoreRepository.findAll());
        return "form-replica";
    }

    @PostMapping("/spettacolo/{spettacoloId}/salva-replica")
    public String salvaReplica(@PathVariable Long spettacoloId,
                               @ModelAttribute("replicaForm") ReplicaFormDTO replicaForm,
                               RedirectAttributes redirectAttributes) {
        try {
            adminService.aggiungiReplica(spettacoloId, replicaForm);
            redirectAttributes.addFlashAttribute("successMessage", "Replica aggiunta con successo!");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/spettacolo/" + spettacoloId + "/aggiungi-replica";
        }
        return "redirect:/admin/dashboard";
    }
}
