package com.ticketingsystem.yuzhonblog.repository;
import com.ticketingsystem.yuzhonblog.entity.SteamLibraryConfig;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface SteamLibraryConfigRepository extends JpaRepository<SteamLibraryConfig,Long>{
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from SteamLibraryConfig c where c.id=1") Optional<SteamLibraryConfig> findLocked();
}
