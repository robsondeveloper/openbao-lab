package br.gov.mt.pjc.openbaolab.core.exceptions;

import br.gov.mt.pjc.openbaolab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoException;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoIndisponivelException;
import br.gov.mt.pjc.openbaolab.shared.openbao.RegistroChamadas;
import br.gov.mt.pjc.openbaolab.shared.postgres.BancoIndisponivelException;
import io.quarkus.arc.Arc;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.List;

/**
 * Converte exceções num corpo JSON simples: {@code {"status", "mensagem", "chamadas"}}. As chamadas
 * feitas até o erro vão junto, para o terminal mostrar exatamente onde o OpenBao recusou.
 *
 * <p>Erros de Bean Validation continuam com o formato padrão do Quarkus (status 400 + violations).
 */
public class ManipuladorExcecoes {

    private static final Logger LOG = Logger.getLogger(ManipuladorExcecoes.class);

    @Inject
    RegistroChamadas registro;

    @ServerExceptionMapper
    public Response mapear(WebApplicationException excecao) {
        return responder(excecao.getResponse().getStatus(), excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(OpenBaoException excecao) {
        if (excecao.selado()) {
            return responder(503, "O OpenBao está selado: ele não consegue ler nada até ser deslacrado. "
                    + "Abra a página Selo e envie 3 das 5 partes da chave.");
        }
        return switch (excecao.getStatus()) {
            case 403 -> responder(403, "O OpenBao negou o acesso (permission denied): o token não tem uma "
                    + "política que libere /v1/" + excecao.getCaminho() + ".");
            case 404 -> responder(404, "Não encontrado no OpenBao: /v1/" + excecao.getCaminho()
                    + (excecao.getErros().isEmpty() ? "" : " — " + excecao.getMessage()));
            case 400, 405, 409, 412, 429 -> responder(excecao.getStatus(), "O OpenBao recusou a requisição: " + excecao.getMessage());
            default -> {
                LOG.errorf("OpenBao respondeu %d em /v1/%s: %s", excecao.getStatus(), excecao.getCaminho(), excecao.getMessage());
                yield responder(502, "O OpenBao respondeu com erro " + excecao.getStatus() + ": " + excecao.getMessage());
            }
        };
    }

    @ServerExceptionMapper
    public Response mapear(OpenBaoIndisponivelException excecao) {
        LOG.warn(excecao.getMessage());
        return responder(503, excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(BancoIndisponivelException excecao) {
        LOG.warn(excecao.getMessage(), excecao.getCause());
        return responder(503, excecao.getMessage());
    }

    private Response responder(int status, String mensagem) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErroDto(status, mensagem, chamadas()))
                .build();
    }

    private List<ChamadaDto> chamadas() {
        return Arc.container().requestContext().isActive() ? registro.chamadas() : List.of();
    }
}
