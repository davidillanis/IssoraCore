package com.issora.core.infrastructure.graphql.dto;


import com.issora.core.infrastructure.util.EMessage;

import java.util.Collections;
import java.util.List;

public class GraphQLResponseDTO<T> {
    private boolean isSuccess;
    private EMessage message;
    private List<String> errors;
    private T data;

    private GraphQLResponseDTO(boolean isSuccess, EMessage message, List<String> errors, T data) {
        this.isSuccess = isSuccess;
        this.message = message;
        this.errors = errors;
        this.data = data;
    }

    public GraphQLResponseDTO(){
    }

    public static <T> GraphQLResponseDTO<T> success(T data) {
        return new GraphQLResponseDTO<>(true, EMessage.SUCCESSFUL, Collections.emptyList(), data);
    }

    public static <T> GraphQLResponseDTO<T> error(EMessage message, List<String> errors) {
        errors=errors == null ? Collections.emptyList() : errors;
        GraphQLResponseDTO<T> res = new GraphQLResponseDTO<>(false, message, errors, null);
        loggerError(res);
        return res;
    }

    public static <T> GraphQLResponseDTO<T> error(EMessage message, String error) {
        GraphQLResponseDTO<T> res = new GraphQLResponseDTO<>(false, message, List.of(error), null);
        loggerError(res);
        return res;
    }

    public boolean isSuccess() {
        return isSuccess;
    }

    public EMessage getMessage() {
        return message;
    }

    public List<String> getErrors() {
        return errors;
    }

    public T getData() {
        return data;
    }

    public static void loggerError(GraphQLResponseDTO<?> response){
        System.out.println("#########################");
        System.out.println("#########################");
        System.out.println("#########################");
        System.out.println("#########################");
        System.out.println(response);
        System.out.println("#########################");
        System.out.println("#########################");
        System.out.println("#########################");
        System.out.println("#########################");
    }

    @Override
    public String toString() {
        return "GraphQLResponseDTO{" +
                "success=" + isSuccess +
                ", message=" + message +
                ", errors=" + errors +
                ", data=" + data +
                '}';
    }
}