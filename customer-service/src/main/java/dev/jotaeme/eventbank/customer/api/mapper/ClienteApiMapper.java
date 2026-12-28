package dev.jotaeme.eventbank.customer.api.mapper;

import dev.jotaeme.eventbank.customer.api.dto.ClienteRequest;
import dev.jotaeme.eventbank.customer.api.dto.ClienteResponse;
import dev.jotaeme.eventbank.customer.api.dto.PageResponse;
import dev.jotaeme.eventbank.customer.application.dto.ClienteCommand;
import dev.jotaeme.eventbank.customer.application.dto.ClientePageView;
import dev.jotaeme.eventbank.customer.application.dto.ClienteView;

public final class ClienteApiMapper {

    private ClienteApiMapper() {
    }

    public static ClienteCommand toCommand(ClienteRequest request) {
        return new ClienteCommand(
                request.nombre(),
                request.identificacion(),
                request.direccion(),
                request.telefono(),
                request.contrasena(),
                request.estado(),
                request.genero(),
                request.edad()
        );
    }

    public static ClienteResponse toResponse(ClienteView view) {
        return new ClienteResponse(
                view.id(),
                view.nombre(),
                view.identificacion(),
                view.direccion(),
                view.telefono(),
                view.genero(),
                view.edad(),
                view.estado()
        );
    }

    public static PageResponse<ClienteResponse> toPageResponse(ClientePageView page) {
        return new PageResponse<>(
                page.content().stream().map(ClienteApiMapper::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()
        );
    }
}
