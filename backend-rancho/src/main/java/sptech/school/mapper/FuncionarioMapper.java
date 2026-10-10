package sptech.school.mapper;

import sptech.school.dto.request.FuncionarioRequest;
import sptech.school.dto.response.FuncionarioResponse;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;
import sptech.school.entity.EnderecoFuncionario;
import java.math.RoundingMode;

public class FuncionarioMapper {

    public static Funcionario toEntity(FuncionarioRequest request, Setor setor) {

        Funcionario funcionario = new Funcionario();
        funcionario.setNome(request.getNome());
        funcionario.setTelefone(request.getTelefone());
        funcionario.setSetor(setor);
        funcionario.setChavePix(request.getChavePix());
        funcionario.setValorDiaria(request.getValorDiaria());
        funcionario.setAjudaTransporte(request.getAjudaTransporte());

        return funcionario;
    }


    public static FuncionarioResponse toResponse(Funcionario funcionario) {
        return toResponse(funcionario, null);
    }

    public static FuncionarioResponse toResponse(Funcionario funcionario, EnderecoFuncionario endereco) {
        return toResponse(funcionario, endereco, null, 0L);
        }

        public static FuncionarioResponse toResponse(Funcionario funcionario, EnderecoFuncionario endereco,
            Double mediaAvaliacoes, Long quantidadeAvaliacoes) {

        FuncionarioResponse response = new FuncionarioResponse();

        response.setId(funcionario.getId());
        response.setNome(funcionario.getNome());
        response.setTelefone(funcionario.getTelefone());
        response.setChavePix(funcionario.getChavePix());
        response.setSetor(funcionario.getSetor().getNome());
        response.setSetorId(funcionario.getSetor().getId());
        if (endereco != null) {
            response.setCep(endereco.getCep());
        }
        response.setValorDiaria(funcionario.getValorDiaria());
        response.setAjudaTransporte(funcionario.getAjudaTransporte());
        response.setStatus(funcionario.getStatus());
        response.setCriadoEm(funcionario.getCriadoEm());
        response.setMediaAvaliacoes(mediaAvaliacoes == null ? null :
            java.math.BigDecimal.valueOf(mediaAvaliacoes).setScale(1, RoundingMode.HALF_UP).doubleValue());
        response.setQuantidadeAvaliacoes(quantidadeAvaliacoes == null ? 0L : quantidadeAvaliacoes);

        return response;
    }
}