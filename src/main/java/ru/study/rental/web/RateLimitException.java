package ru.study.rental.web;

public class RateLimitException extends RuntimeException {
    public RateLimitException() { super("Лимит: не более 3 договоров за 60 секунд на одного клиента."); }
}
