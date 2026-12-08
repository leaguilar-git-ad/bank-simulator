package com.leandro.learning.bank.controllers;

import com.leandro.learning.bank.entities.*;
import com.leandro.learning.bank.models.BankOrchestrator;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import io.smallrye.common.annotation.Blocking;
import java.util.Map;

@Path("/api/v1/bank/transactions")
@Produces(MediaType.APPLICATION_JSON)
public class BankController {
    private final BankOrchestrator orchestrator;
    @Inject
    public BankController(BankOrchestrator orchestrator) { this.orchestrator = orchestrator; }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public BankPaymentResponse create(@NotNull @Valid CreateBankRequest request) {
        return orchestrator.create(request);
    }

    @GET
    @Path("/{reference}")
    public BankPaymentResponse find(@PathParam("reference") String reference) {
        return orchestrator.find(reference);
    }

    @POST
    @Blocking
    @Path("/{reference}/debit")
    public Response debit(@PathParam("reference") String reference) {
        var outcome = orchestrator.debit(reference);
        if (outcome.genericError()) {
            return Response.ok(Map.of("error", true, "mensaje", "No se pudo realizar la transaccion, intente mas tarde.")).build();
        }
        return Response.ok(outcome.response()).build();
    }

    @PUT
    @Consumes(MediaType.APPLICATION_JSON)
    @Path("/{reference}/simulation")
    public BankTransactionView configure(@PathParam("reference") String reference, @NotNull @Valid SimulationRequest request) {
        return orchestrator.configure(reference, request);
    }

    @GET
    @Path("/{reference}/inspection")
    public BankTransactionView inspect(@PathParam("reference") String reference) {
        return orchestrator.inspect(reference);
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Path("/{reference}/resolve")
    public BankTransactionView resolve(@PathParam("reference") String reference, @NotNull @Valid ConfirmationRequest request) {
        return orchestrator.resolve(reference, request.status());
    }
}
