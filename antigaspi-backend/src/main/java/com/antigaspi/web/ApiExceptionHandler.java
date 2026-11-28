package com.antigaspi.web;

import com.antigaspi.web.Dtos.MessageView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static ResponseEntity<MessageView> reply(HttpStatus s, String m) {
        return ResponseEntity.status(s).body(new MessageView(m));
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<MessageView> api(ApiException e) {
        return reply(e.status(), e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestPartException.class})
    ResponseEntity<MessageView> unreadable(Exception e) {
        return reply(HttpStatus.BAD_REQUEST, "Requête invalide.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<MessageView> tooBig(Exception e) {
        return reply(HttpStatus.PAYLOAD_TOO_LARGE, "Cette image dépasse 8 Mo : choisissez-en une plus légère.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<MessageView> integrity(DataIntegrityViolationException e) {
        log.warn("Violation d'intégrité", e);
        return reply(HttpStatus.CONFLICT, "Cette opération entre en conflit avec des données existantes.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<MessageView> method(Exception e) {
        return reply(HttpStatus.METHOD_NOT_ALLOWED, "Méthode non autorisée.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<MessageView> missing(Exception e) {
        return reply(HttpStatus.NOT_FOUND, "Ressource introuvable.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<MessageView> other(Exception e) {
        log.error("Erreur inattendue", e);
        return reply(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur est survenue. Réessayez.");
    }
}
