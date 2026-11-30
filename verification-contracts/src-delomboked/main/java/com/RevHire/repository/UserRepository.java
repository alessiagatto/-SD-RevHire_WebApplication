package com.RevHire.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RevHire.entity.User;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Logger logger = LogManager.getLogger(UserRepository.class);

    /*@ public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    Optional<User> findByEmail(String email);

    /*@ also public behavior
      @   requires entity != null;
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    <S extends User> S save(S entity);

    /*@ also public normal_behavior
      @   assignable \everything;
      @   ensures \result != null;
      @*/
    Optional<User> findById(Long id);

    boolean existsByEmail(String email);

}