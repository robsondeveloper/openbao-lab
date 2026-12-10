package br.gov.mt.pjc.openbaolab.features.politicas.services;

import br.gov.mt.pjc.openbaolab.features.politicas.dtos.PoliticaDto;
import br.gov.mt.pjc.openbaolab.shared.constants.Lab;
import br.gov.mt.pjc.openbaolab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.openbaolab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.openbao.RespostaBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import java.util.List;
import java.util.Map;

/**
 * Políticas ACL em HCL. Tudo é negado por padrão; uma política libera capabilities
 * (create, read, update, patch, delete, list, sudo, deny) em caminhos da API.
 */
@ApplicationScoped
public class PoliticaService {

    private static final String HCL_ROOT = """
            # A política "root" é embutida no OpenBao: libera TUDO.
            # Ela não tem HCL, não pode ser alterada nem apagada.
            # Só o token raiz (e tokens criados a partir dele com root) a possuem.
            """;

    @Inject
    OpenBaoClient bao;

    @Inject
    RegistroChamadas registro;

    public ResultadoDto<List<String>> listar() {
        RespostaBao resposta = bao.exigir(RequisicaoBao.list("sys/policies/acl").cli("bao policy list"));
        return registro.resultado(JsonUtils.textos(resposta.dados(), "keys"));
    }

    public ResultadoDto<PoliticaDto> buscar(String nome) {
        return registro.resultado(ler(nome));
    }

    public ResultadoDto<PoliticaDto> salvar(String nome, String hcl) {
        if ("root".equals(nome)) {
            throw new BadRequestException("A política root é embutida e não pode ser alterada.");
        }
        bao.exigir(RequisicaoBao.put("sys/policies/acl/" + nome).corpo(Map.of("policy", hcl))
                .cli("bao policy write " + nome + " " + nome + ".hcl"));
        return registro.resultado(ler(nome));
    }

    public ResultadoDto<RemocaoDto> excluir(String nome) {
        if (Lab.POLITICAS_EMBUTIDAS.contains(nome)) {
            throw new BadRequestException("A política " + nome + " é embutida no OpenBao e não pode ser apagada.");
        }
        ler(nome);
        bao.exigir(RequisicaoBao.delete("sys/policies/acl/" + nome).cli("bao policy delete " + nome));
        return registro.resultado(new RemocaoDto(nome, true));
    }

    private PoliticaDto ler(String nome) {
        if ("root".equals(nome)) {
            return new PoliticaDto(nome, HCL_ROOT, true);
        }
        RespostaBao resposta = bao.exigir(RequisicaoBao.get("sys/policies/acl/" + nome).aceitar(404)
                .cli("bao policy read " + nome));
        if (!resposta.sucesso()) {
            throw new NotFoundException("Política não encontrada: " + nome);
        }
        return new PoliticaDto(nome, JsonUtils.texto(resposta.dados(), "policy"), Lab.POLITICAS_EMBUTIDAS.contains(nome));
    }
}
