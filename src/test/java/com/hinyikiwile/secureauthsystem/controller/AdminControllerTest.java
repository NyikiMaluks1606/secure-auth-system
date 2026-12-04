
package com.hinyikiwile.secureauthsystem.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hinyikiwile.secureauthsystem.config.SecurityConfig;
import com.hinyikiwile.secureauthsystem.dto.UpdateUserRoleRequest;
import com.hinyikiwile.secureauthsystem.entity.Role;
import com.hinyikiwile.secureauthsystem.entity.User;
import com.hinyikiwile.secureauthsystem.exception.UserNotFoundException;
import com.hinyikiwile.secureauthsystem.jwt.JwtService;
import com.hinyikiwile.secureauthsystem.service.UserService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({
        AdminController.class,
        AdminUserController.class
})
@Import(SecurityConfig.class)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void shouldAllowAdminToAccessDashboard() throws Exception {

        mockMvc.perform(get("/api/admin/dashboard")
                        .with(user("admin")
                                .roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string("Welcome Admin!"));
    }

    @Test
    void shouldDenyUserAccessToAdminDashboard() throws Exception {

        mockMvc.perform(get("/api/admin/dashboard")
                        .with(user("testuser")
                                .roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectUnauthenticatedAccessToAdminDashboard() throws Exception {

        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAdminToViewAllUsers() throws Exception {

        User user = new User();
        user.setId(1L);
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setEmail("john@example.com");
        user.setEnabled(true);
        user.setRole(Role.USER);

        when(userService.getAllUsers()).thenReturn(List.of(user));

        mockMvc.perform(get("/api/admin/users")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].firstName").value("John"))
                .andExpect(jsonPath("$[0].lastName").value("Doe"))
                .andExpect(jsonPath("$[0].email").value("john@example.com"))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[0].role").value("USER"))
                .andExpect(jsonPath("$[0].password").doesNotExist());

        verify(userService).getAllUsers();
    }

    @Test
    void shouldAllowAdminToViewUserById() throws Exception {

        User user = new User();
        user.setId(1L);
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setEmail("john@example.com");
        user.setEnabled(true);
        user.setRole(Role.USER);

        when(userService.getUserById(1L)).thenReturn(Optional.of(user));

        mockMvc.perform(get("/api/admin/users/1")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userService).getUserById(1L);
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {

        when(userService.getUserById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/admin/users/999")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found."));

        verify(userService).getUserById(999L);
    }

    @Test
    void shouldAllowAdminToUpdateUserRole() throws Exception {

        User updatedUser = new User();
        updatedUser.setId(1L);
        updatedUser.setFirstName("John");
        updatedUser.setLastName("Doe");
        updatedUser.setEmail("john@example.com");
        updatedUser.setEnabled(true);
        updatedUser.setRole(Role.ADMIN);

        when(userService.updateUserRole(1L, Role.ADMIN))
                .thenReturn(updatedUser);

        UpdateUserRoleRequest request = new UpdateUserRoleRequest();
        request.setRole(Role.ADMIN);

        mockMvc.perform(put("/api/admin/users/1/role")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userService).updateUserRole(1L, Role.ADMIN);
    }

    @Test
    void shouldRejectRoleUpdateWhenRoleIsNull() throws Exception {

        String request = """
            {
                "role": null
            }
            """;

        mockMvc.perform(put("/api/admin/users/1/role")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Role is required."));

        verify(userService, never()).updateUserRole(anyLong(), any());
    }

    @Test
    void shouldRejectInvalidRoleValue() throws Exception {

        String request = """
            {
                "role": "SUPERADMIN"
            }
            """;

        mockMvc.perform(put("/api/admin/users/1/role")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid request body. Please provide a valid role."));

        verify(userService, never()).updateUserRole(anyLong(), any());
    }

    @Test
    void shouldAllowAdminToDeleteUser() throws Exception {

        mockMvc.perform(delete("/api/admin/users/1")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string("User deleted successfully."));

        verify(userService).deleteUser(1L);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingNonexistentUser() throws Exception {

        doThrow(new UserNotFoundException("User not found."))
                .when(userService).deleteUser(999L);

        mockMvc.perform(delete("/api/admin/users/999")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found."));

        verify(userService).deleteUser(999L);
    }

    @Test
    void shouldDenyUserAccessToDeleteUser() throws Exception {

        mockMvc.perform(delete("/api/admin/users/1")
                        .with(user("testuser").roles("USER")))
                .andExpect(status().isForbidden());

        verify(userService, never()).deleteUser(anyLong());
    }

    @Test
    void shouldRejectUnauthenticatedAccessToUserList() throws Exception {

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());

        verify(userService, never()).getAllUsers();
    }

    @Test
    void shouldDenyUserAccessToUpdateUserRole() throws Exception {

        String request = """
            {
                "role": "ADMIN"
            }
            """;

        mockMvc.perform(put("/api/admin/users/1/role")
                        .with(user("testuser").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden());

        verify(userService, never()).updateUserRole(anyLong(), any());
    }
}
