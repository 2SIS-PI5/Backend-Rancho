package sptech.school.mapper;

import sptech.school.entity.EnderecoFuncionario;
import sptech.school.entity.Funcionario;

public class EnderecoFuncionarioMapper {

    public static EnderecoFuncionario toEntity(String cep, Funcionario funcionario) {

        EnderecoFuncionario endereco = new EnderecoFuncionario();

        endereco.setCep(cep);
        endereco.setFuncionario(funcionario);

        return endereco;
    }
}