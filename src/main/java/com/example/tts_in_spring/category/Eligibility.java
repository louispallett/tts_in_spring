package com.example.tts_in_spring.category;

public enum Eligibility {
	MALE, FEMALE, ANY;
	
	public boolean accepts(boolean male) {
		return switch (this) {
			case MALE -> male;
			case FEMALE -> !male;
			case ANY -> true;
		};
	}
}
