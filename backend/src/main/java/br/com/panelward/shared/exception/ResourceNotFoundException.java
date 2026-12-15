package br.com.panelward.shared.exception;

// Quando um recurso não existir
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String mensagem) {
        super(mensagem);
    }
}
