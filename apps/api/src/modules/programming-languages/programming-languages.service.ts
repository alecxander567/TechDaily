import { programmingLanguagesRepository } from "./programming-languages.repository";

export const programmingLanguagesService = {
  async list() {
    const languages = await programmingLanguagesRepository.listActive();
    return languages.map((language) => ({
      id: language.id,
      name: language.name,
      slug: language.slug,
    }));
  },
};
