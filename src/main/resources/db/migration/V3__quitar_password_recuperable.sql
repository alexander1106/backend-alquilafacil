-- Las contraseñas solo se guardan como hash (BCrypt). Se elimina la copia cifrada reversible.
alter table usuarios drop column password_cifrada;
