package sptech.school.mapper;

import sptech.school.dto.request.AvaliacaoRequest;
import sptech.school.dto.response.AvaliacaoFuncionarioResponse;
import sptech.school.dto.response.AvaliacaoResponse;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;

import java.util.List;


public class AvaliacaoMapper {

    public static AvaliacaoResponse toResponse(Avaliacao avaliacao) {

        AvaliacaoResponse response = new AvaliacaoResponse();

        response.setNome(avaliacao.getFuncionario().getNome());
        response.setFuncionarioId(avaliacao.getFuncionario().getId());
        response.setNota(avaliacao.getNota());
        response.setDescricao(avaliacao.getDescricao());

        return response;
    }

    public static Avaliacao toEntity(AvaliacaoRequest request, Funcionario funcionario) {

        Avaliacao avaliacao = new Avaliacao();

        avaliacao.setDescricao(request.getDescricao());
        avaliacao.setNota(request.getNota());
        avaliacao.setFuncionario(funcionario);

        return avaliacao;
    }

    public static AvaliacaoFuncionarioResponse toFuncionarioResponse(Funcionario funcionario,
            List<Avaliacao> avaliacoes) {

        AvaliacaoFuncionarioResponse response = new AvaliacaoFuncionarioResponse();

        double media = avaliacoes.stream()
                .mapToInt(Avaliacao::getNota)
                .average()
                .orElse(0.0);

        response.setFuncionarioId(funcionario.getId());
        response.setNome(funcionario.getNome());
        response.setCargo(funcionario.getSetor().getNome());
        response.setMediaAvaliacoes(media);
        response.setQuantidadeAvaliacoes((long) avaliacoes.size());

        return response;
    }
}
