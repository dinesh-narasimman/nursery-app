package com.example.userService.Controller;

import com.example.userService.Model.Role;
import com.example.userService.Model.User;
import com.example.userService.Model.UserDao;
import com.example.userService.UserService.JwtService;
import com.example.userService.UserService.UserService;
import feign.Response;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    UserService userService;

    @Autowired
    JwtService jwtService;

    @Autowired
    AuthenticationManager authenticationManager;

    @GetMapping("/get/{id}")
    public ResponseEntity<User> getUser(@PathVariable Long id) {
        User user = userService.getUser(id);
        return new ResponseEntity(user, HttpStatus.OK);
    }

    @PostMapping("/register")
    public ResponseEntity<User> createUser(@RequestBody User user)
    {
        user.setRole(Role.USER);

        return new ResponseEntity<>(
                userService.createUser(user),
                HttpStatus.CREATED
        );
    }

    @PostMapping("login")
    public String login(@RequestBody UserDao user)
    {
        Authentication authentication= authenticationManager
                .authenticate(new UsernamePasswordAuthenticationToken(user.getUsername(),user.getPassword()));

        if(authentication.isAuthenticated())
        {
            User dbUser = userService.findByUsername(user.getUsername());

            return jwtService.generateToken(
                    dbUser.getUserId(),
                    dbUser.getUsername(),
                    dbUser.getRole()
            );
        }
        else
        {
            return "Failure";
        }
    }
    @DeleteMapping("delete/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable Long id)
    {
        userService.deleteUser(id);
        return new ResponseEntity<String>("Deleted Successfully",HttpStatus.OK);
    }


}
