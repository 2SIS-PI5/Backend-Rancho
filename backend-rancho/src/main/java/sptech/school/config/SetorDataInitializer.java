package sptech.school.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import sptech.school.entity.Setor;
import sptech.school.repository.SetorRepository;

import java.util.List;

@Component
@RequiredArgsConstructor
public class SetorDataInitializer implements ApplicationRunner {

    private final SetorRepository setorRepository;

    @Override
    public void run(ApplicationArguments args) {

        for (String nome : List.of("Salão", "Cozinha", "Atividades")) {

            if (!setorRepository.existsByNomeIgnoreCase(nome)) {

                Setor setor = new Setor();
                setor.setNome(nome);

                setorRepository.save(setor);
            }
        }
    }
}