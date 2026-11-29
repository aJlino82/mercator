package br.com.mercator.customers;

/** Dados cadastrais do cliente já desembrulhados do corpo HTTP (a entidade valida e normaliza). */
record CustomerData(String name, String phone, String email, String document, String notes) {
}
