package com.jmmm.pos_project.catalogo.application.service;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoRequest;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto.ProductoResponse;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence.ProductoJpaRepository;