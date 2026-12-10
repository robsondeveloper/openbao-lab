package br.gov.mt.pjc.openbaolab.features.sistema.services;

import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoClient;
import br.gov.mt.pjc.openbaolab.shared.openbao.OpenBaoIndisponivelException;
import br.gov.mt.pjc.openbaolab.shared.openbao.RequisicaoBao;
import br.gov.mt.pjc.openbaolab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import tools.jackson.databind.JsonNode;

/**
 * Pronto quando o OpenBao responde — mesmo selado (deslacrar faz parte do laboratório).
 * GET /q/health/ready
 */
@Readiness
@ApplicationScoped
public class OpenBaoHealthCheck implements HealthCheck {

    @Inject
    OpenBaoClient bao;

    @Override
    public HealthCheckResponse call() {
        try {
            JsonNode selo = bao.executar(RequisicaoBao.get("sys/seal-status").semToken().silenciosa()).getCorpo();
            return HealthCheckResponse.named("openbao")
                    .up()
                    .withData("url", bao.url())
                    .withData("inicializado", JsonUtils.logico(selo, "initialized"))
                    .withData("selado", JsonUtils.logico(selo, "sealed"))
                    .build();
        } catch (OpenBaoIndisponivelException e) {
            return HealthCheckResponse.named("openbao").down().withData("url", bao.url()).build();
        }
    }
}
