package sptech.school.mapper;

import sptech.school.dto.request.FuncionarioRequest;
import sptech.school.dto.response.FuncionarioResponse;
import sptech.school.entity.EnderecoFuncionario;
import sptech.school.entity.Funcionario;
import sptech.school.entity.Setor;

public class FuncionarioMapper {

    public static Funcionario toEntity(FuncionarioRequest request, Setor setor) {
        Funcionario funcionario = new Funcionario();
        funcionario.setNome(request.getNome());
        funcionario.setTelefone(request.getTelefone());
        funcionario.setEmail(request.getEmail() == null ? null : request.getEmail().trim().toLowerCase());
        funcionario.setSetor(setor);
        funcionario.setChavePix(request.getChavePix());
        funcionario.setValorDiaria(request.getValorDiaria());
        funcionario.setAjudaTransporte(request.getAjudaTransporte());
        return funcionario;
    }

    public static FuncionarioResponse toResponse(
            Funcionario funcionario,
            EnderecoFuncionario endereco,
            Double mediaAvaliacao, Long quantidadeAvaliacoes) {

        FuncionarioResponse response = new FuncionarioResponse();

        response.setId(funcionario.getId());
        response.setNome(funcionario.getNome());
        response.setTelefone(funcionario.getTelefone());
        response.setEmail(funcionario.getEmail());

        if (endereco != null) {
            response.setCep(endereco.getCep());
        }

        response.setChavePix(funcionario.getChavePix());
        response.setSetor(funcionario.getSetor().getNome());
        response.setSetorId(funcionario.getSetor().getId());
        response.setValorDiaria(funcionario.getValorDiaria());
        response.setAjudaTransporte(funcionario.getAjudaTransporte());
        response.setStatus(funcionario.getStatus());
        response.setCriadoEm(funcionario.getCriadoEm());

        response.setMediaAvaliacao(mediaAvaliacao);
        response.setQuantidadeAvaliacoes(quantidadeAvaliacoes);

        return response;
    }
}
