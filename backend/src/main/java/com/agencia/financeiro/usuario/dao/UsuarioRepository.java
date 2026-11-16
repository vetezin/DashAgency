package com.agencia.financeiro.usuario.dao;

import com.agencia.financeiro.usuario.model.Usuario;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    @Query("select u from Usuario u join fetch u.empresa where lower(u.email) = :identificador or lower(u.nomeUsuario) = :identificador")
    Optional<Usuario> buscarPorIdentificador(String identificador);

    @Query("select u from Usuario u join fetch u.empresa where u.id = :id and u.ativo = true")
    Optional<Usuario> buscarAtivoPorId(Long id);
    @Modifying
    @Query("update Usuario u set u.modoEscuro = :modoEscuro, u.atualizadoEm = :atualizadoEm "
            + "where u.id = :id and u.empresa.id = :empresaId and u.ativo = true")
    int atualizarPreferencias(Long id, Long empresaId, boolean modoEscuro, OffsetDateTime atualizadoEm);

    @Query("select u from Usuario u where u.empresa.id = :empresaId")
    List<Usuario> buscarPorEmpresaId(Long empresaId);
}
