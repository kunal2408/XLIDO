package com.crio.xlido;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class App {
    // Data structures
    private List<User> users = new ArrayList<>();
    private List<Event> events = new ArrayList<>();
    private List<Question> questions = new ArrayList<>();
    private int userIdCounter = 1;
    private int eventIdCounter = 1;
    private int questionIdCounter = 1;

    // Inner classes
    static class User {
        int id;
        String email;
        String password;

        User(int id, String email, String password) {
            this.id = id;
            this.email = email;
            this.password = password;
        }
    }

    static class Event {
        int id;
        String name;
        int organizerId;

        Event(int id, String name, int organizerId) {
            this.id = id;
            this.name = name;
            this.organizerId = organizerId;
        }
    }

    static class Question {
        int id;
        String content;
        int authorId;
        int eventId;
        int votes;
        List<Reply> replies;
        Set<Integer> upvoters;

        Question(int id, String content, int authorId, int eventId) {
            this.id = id;
            this.content = content;
            this.authorId = authorId;
            this.eventId = eventId;
            this.votes = 0;
            this.replies = new ArrayList<>();
            this.upvoters = new HashSet<>();
        }
    }

    static class Reply {
        int userId;
        String content;

        Reply(int userId, String content) {
            this.userId = userId;
            this.content = content;
        }
    }

    public static void main(String[] args) {
        if (args.length == 1) {
            List<String> commandLineArgs = new LinkedList<>(Arrays.asList(args));
            String inputFile = commandLineArgs.get(0).split("=")[1];
            try {
                List<String> file_commands = Files.readAllLines(Paths.get(inputFile));
                new App().run(file_commands);
            } catch (IOException e) {
                e.printStackTrace();
            }
            return;
        }

        List<String> inplace_commands = new LinkedList<>();
        new App().run(inplace_commands);
    }

    public void run(List<String> commands) {
        Iterator<String> it = commands.iterator();
        while (it.hasNext()) {
            String line = it.next();
            if (line == null) break;
            List<String> tokens = Arrays.asList(line.split(","));
            try {
                switch (tokens.get(0)) {
                    case "CREATE_USER":
                        createUser(tokens);
                        break;
                    case "CREATE_EVENT":
                        createEvent(tokens);
                        break;
                    case "DELETE_EVENT":
                        deleteEvent(tokens);
                        break;
                    case "ADD_QUESTION":
                        addQuestion(tokens);
                        break;
                    case "DELETE_QUESTION":
                        deleteQuestion(tokens);
                        break;
                    case "UPVOTE_QUESTION":
                        upvoteQuestion(tokens);
                        break;
                    case "REPLY_QUESTION":
                        replyQuestion(tokens);
                        break;
                    case "LIST_QUESTIONS":
                        listQuestions(tokens);
                        break;
                    default:
                        throw new RuntimeException("INVALID_COMMAND");
                }
            } catch (Exception e) {
                System.out.print("ERROR: " + e.getMessage() + "\n");
            }
        }
    }

    private void createUser(List<String> tokens) {
        if (tokens.size() != 3) throw new RuntimeException("INVALID_COMMAND");
        String email = tokens.get(1);
        String password = tokens.get(2);
        User user = new User(userIdCounter++, email, password);
        users.add(user);
        System.out.println("User ID: " + user.id);
    }

    private void createEvent(List<String> tokens) {
        if (tokens.size() != 3) throw new RuntimeException("INVALID_COMMAND");
        String name = tokens.get(1);
        int organizerId = Integer.parseInt(tokens.get(2));
        if (!userExists(organizerId))
            throw new RuntimeException("User with an id " + organizerId + " does not exist");
        Event event = new Event(eventIdCounter++, name, organizerId);
        events.add(event);
        System.out.println("Event ID: " + event.id);
    }

    private void deleteEvent(List<String> tokens) {
        if (tokens.size() != 3) throw new RuntimeException("INVALID_COMMAND");
        int eventId = Integer.parseInt(tokens.get(1));
        int userId = Integer.parseInt(tokens.get(2));
        if (!userExists(userId))
            throw new RuntimeException("User with an id " + userId + " does not exist");
        Event event = getEventById(eventId);
        if (event == null)
            throw new RuntimeException("Event with an id " + eventId + " does not exist");
        if (event.organizerId != userId)
            throw new RuntimeException(
                    "User with an id " + userId + " is not a organizer of Event with an id " + eventId);
        events.remove(event);
        questions.removeIf(q -> q.eventId == eventId);
        System.out.println("EVENT_DELETED " + eventId);
    }

    private void addQuestion(List<String> tokens) {
        if (tokens.size() != 4) throw new RuntimeException("INVALID_COMMAND");
        String content = tokens.get(1);
        int authorId = Integer.parseInt(tokens.get(2));
        int eventId = Integer.parseInt(tokens.get(3));
        if (!userExists(authorId))
            throw new RuntimeException("User with an id " + authorId + " does not exist");
        if (!eventExists(eventId))
            throw new RuntimeException("Event with an id " + eventId + " does not exist");
        Question question = new Question(questionIdCounter++, content, authorId, eventId);
        questions.add(question);
        System.out.println("Question ID: " + question.id);
    }

    private void deleteQuestion(List<String> tokens) {
        if (tokens.size() != 3) throw new RuntimeException("INVALID_COMMAND");
        int questionId = Integer.parseInt(tokens.get(1));
        int userId = Integer.parseInt(tokens.get(2));
        if (!userExists(userId))
            throw new RuntimeException("User with an id " + userId + " does not exist");
        Question question = getQuestionById(questionId);
        if (question == null)
            throw new RuntimeException("Question with an id " + questionId + " does not exist");
        if (question.authorId != userId)
            throw new RuntimeException(
                    "User with an id " + userId + " is not an author of question with an id " + questionId);
        questions.remove(question);
        System.out.println("QUESTION_DELETED " + questionId);
    }

    private void upvoteQuestion(List<String> tokens) {
        if (tokens.size() != 3) throw new RuntimeException("INVALID_COMMAND");
        int questionId = Integer.parseInt(tokens.get(1));
        int userId = Integer.parseInt(tokens.get(2));
        if (!userExists(userId))
            throw new RuntimeException("User with an id " + userId + " does not exist");
        Question question = getQuestionById(questionId);
        if (question == null)
            throw new RuntimeException("Question with an id " + questionId + " does not exist");
        if (question.upvoters.contains(userId))
            throw new RuntimeException(
                    "User with an id " + userId + " has already upvoted a question with an id " + questionId);
        question.upvoters.add(userId);
        question.votes++;
        System.out.println("QUESTION_UPVOTED " + questionId);
    }

    private void replyQuestion(List<String> tokens) {
        if (tokens.size() != 4) throw new RuntimeException("INVALID_COMMAND");
        String content = tokens.get(1);
        int questionId = Integer.parseInt(tokens.get(2));
        int userId = Integer.parseInt(tokens.get(3));
        if (!userExists(userId))
            throw new RuntimeException("User with an id " + userId + " does not exist");
        Question question = getQuestionById(questionId);
        if (question == null)
            throw new RuntimeException("Question with an id " + questionId + " does not exist");
        question.replies.add(new Reply(userId, content));
        System.out.println("REPLY_ADDED");
    }

    private void listQuestions(List<String> tokens) {
        if (tokens.size() != 3) throw new RuntimeException("INVALID_COMMAND");
        int eventId = Integer.parseInt(tokens.get(1));
        String sortType = tokens.get(2);
    
        if (!eventExists(eventId)) {
            System.out.println("ERROR: Event with an id " + eventId + " does not exist");
            return;
        }
    
        // Filter questions for this event
        List<Question> eventQuestions = new ArrayList<>();
        for (Question q : questions) {
            if (q.eventId == eventId) eventQuestions.add(q);
        }
    
        // Sort questions
        if ("POPULAR".equals(sortType)) {
            eventQuestions.sort((q1, q2) -> {
                if (q1.votes != q2.votes) return Integer.compare(q2.votes, q1.votes);
                return Integer.compare(q1.id, q2.id);
            });
        } else if ("RECENT".equals(sortType)) {
            eventQuestions.sort((q1, q2) -> Integer.compare(q2.id, q1.id));
        } else {
            throw new RuntimeException("INVALID_COMMAND");
        }
    
        // Print each question in expected format
        for (int i = 0; i < eventQuestions.size(); i++) {
            Question q = eventQuestions.get(i);
    
            System.out.println("Question ID: " + q.id);
            System.out.println("Content: " + q.content);
            System.out.println("Votes: " + q.votes);
            System.out.println("Replies:");
            for (Reply r : q.replies) {
                System.out.println("  - User " + r.userId + ": " + r.content);
            }
    
            // Always print a blank line after each question
            System.out.println();
        }
    }
    
    
    private boolean userExists(int id) {
        return users.stream().anyMatch(u -> u.id == id);
    }

    private boolean eventExists(int id) {
        return events.stream().anyMatch(e -> e.id == id);
    }

    private Event getEventById(int id) {
        return events.stream().filter(e -> e.id == id).findFirst().orElse(null);
    }

    private Question getQuestionById(int id) {
        return questions.stream().filter(q -> q.id == id).findFirst().orElse(null);
    }
}