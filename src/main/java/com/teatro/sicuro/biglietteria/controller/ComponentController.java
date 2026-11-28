package com.teatro.sicuro.biglietteria.controller;

import com.teatro.sicuro.biglietteria.repository.SpettacoloRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ComponentController {

    private final SpettacoloRepository spettacoloRepository;

    public ComponentController(SpettacoloRepository spettacoloRepository) {
        this.spettacoloRepository = spettacoloRepository;
    }

    /**
     * Componente per la lista spettacoli (usato temporaneamente da admin e utenti).
     */
    @GetMapping("/components/lista-spettacoli")
    public String getListaSpettacoliComponent(Model model) {
        model.addAttribute("spettacoli", spettacoloRepository.findAll());
        model.addAttribute("listaSpettacoli", spettacoloRepository.findAll());
        return "fragments/componenti :: tabella_spettacoli";
    }
}
