package br.com.panelward.shared.exception;

//Utilizado quando uma operação entrar em conflito com o estado atual do sistema
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
