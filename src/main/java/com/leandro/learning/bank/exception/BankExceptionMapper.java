package com.leandro.learning.bank.exception;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;
@Provider
public class BankExceptionMapper implements ExceptionMapper<BankException> {
    public Response toResponse(BankException e) {
        return Response.status(e.status()).entity(Map.of("error", true, "mensaje", e.getMessage())).build();
    }
}
