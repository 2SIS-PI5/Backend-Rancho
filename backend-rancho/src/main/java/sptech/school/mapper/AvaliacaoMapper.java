package sptech.school.mapper;

import sptech.school.dto.request.AvaliacaoRequest;
import sptech.school.dto.response.AvaliacaoFuncionarioResponse;
import sptech.school.dto.response.AvaliacaoResponse;
import sptech.school.entity.Avaliacao;
import sptech.school.entity.Funcionario;

import java.util.List;
import java.math.RoundingMode;
import sptech.school.dto.response.AvaliacaoDetalheResponse;


public class AvaliacaoMapper {

    public static AvaliacaoResponse toResponse(Avaliacao avaliacao) {

        AvaliacaoResponse response = new AvaliacaoResponse();

        response.setNome(avaliacao.getFuncionario().getNome());
        response.setFuncionarioId(avaliacao.getFuncionario().getId());
        response.setNota(avaliacao.getNota());
        response.setDescricao(avaliacao.getDescricao());
        response.setAvaliadorNome(avaliacao.getAvaliadorNome());

        return response;
    }

    public static Avaliacao toEntity(AvaliacaoRequest request, Funcionario funcionario) {

        Avaliacao avaliacao = new Avaliacao();

        String descricao = request.getDescricao();
        avaliacao.setDescricao(descricao == null || descricao.isBlank() ? null : descricao.trim());
        avaliacao.setNota(request.getNota());
        avaliacao.setFuncionario(funcionario);

        return avaliacao;
    }

    public static AvaliacaoFuncionarioResponse toFuncionarioResponse(Funcionario funcionario,
            List<Avaliacao> avaliacoes) {

        double media = avaliacoes.stream()
            .mapToInt(Avaliacao::getNota)
            .average()
            .orElse(0.0);

        return toFuncionarioResponse(funcionario, media, (long) avaliacoes.size());
        }

        public static AvaliacaoFuncionarioResponse toFuncionarioResponse(Funcionario funcionario,
                Double mediaAvaliacoes, Long quantidadeAvaliacoes) {

            AvaliacaoFuncionarioResponse response = new AvaliacaoFuncionarioResponse();

        response.setFuncionarioId(funcionario.getId());
        response.setNome(funcionario.getNome());
        response.setCargo(funcionario.getSetor().getNome());
        response.setMediaAvaliacoes(mediaAvaliacoes == null ? 0.0 :
            java.math.BigDecimal.valueOf(mediaAvaliacoes).setScale(1, RoundingMode.HALF_UP).doubleValue());
        response.setQuantidadeAvaliacoes(quantidadeAvaliacoes == null ? 0L : quantidadeAvaliacoes);
        return response;
    }

    public static AvaliacaoDetalheResponse toDetalheResponse(Avaliacao avaliacao) {
        AvaliacaoDetalheResponse response = new AvaliacaoDetalheResponse();
        response.setId(avaliacao.getId());
        response.setNota(avaliacao.getNota());
        response.setDescricao(avaliacao.getDescricao());
        response.setCriadoEm(avaliacao.getCriadoEm());
        response.setAvaliadorNome(avaliacao.getAvaliadorNome());
        return response;
    }
}
