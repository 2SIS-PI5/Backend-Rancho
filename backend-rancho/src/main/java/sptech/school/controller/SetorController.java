package sptech.school.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sptech.school.dto.response.SetorResponse;
import sptech.school.repository.SetorRepository;

import java.util.List;

@RestController
@RequestMapping("/setores")
@RequiredArgsConstructor
public class SetorController {

    private final SetorRepository setorRepository;

    @GetMapping
    public List<SetorResponse> listar() {
        return setorRepository.findAll().stream()
                .map(setor -> new SetorResponse(setor.getId(), setor.getNome()))
                .toList();
    }
}