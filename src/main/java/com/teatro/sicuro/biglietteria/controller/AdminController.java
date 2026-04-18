package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.model.SpettacoloFormDTO;
import com.teatro.sicuro.biglietteria.repository.SettoreRepository;
import com.teatro.sicuro.biglietteria.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('admin')")
public class AdminController {

    private final AdminService adminService;
    private final SettoreRepository settoreRepository;

    public AdminController(AdminService adminService, SettoreRepository settoreRepository) {
        this.adminService = adminService;
        this.settoreRepository = settoreRepository;
    }

    @GetMapping("/dashboard")
    public String adminDashboard() {
        return "dashboard";
    }

    @GetMapping("/spettacolo/nuovo")
    public String nuovoSpettacoloForm(Model model) {
        if (!model.containsAttribute("spettacoloForm")) {
            model.addAttribute("spettacoloForm", new SpettacoloFormDTO());
        }
        model.addAttribute("tuttiSettori", settoreRepository.findAll());
        return "form-spettacolo"; // Punta a templates/form-spettacolo.html
    }

    @PostMapping("/spettacolo/salva")
    public String salvaSpettacolo(@ModelAttribute("spettacoloForm") SpettacoloFormDTO spettacoloForm,
                                  RedirectAttributes redirectAttributes) {
        try {
            adminService.creaSpettacolo(spettacoloForm);
            redirectAttributes.addFlashAttribute("successMessage", "Spettacolo creato con successo!");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            // Ritorna al form mantenendo i dati inseriti
            redirectAttributes.addFlashAttribute("spettacoloForm", spettacoloForm);
            return "redirect:/admin/spettacolo/nuovo";
        }
        return "redirect:/admin/dashboard";
    }
}
