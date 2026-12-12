-- The platform is about technology. The general domains and words it was first seeded with go,
-- except those a depot or an article already uses: an admin decides what becomes of them.
DELETE FROM categories c
WHERE lower(c.name) IN (
        lower('Droit et sciences politiques'),
        lower('Économie et gestion'),
        lower('Sciences humaines et sociales'),
        lower('Lettres, langues et arts'),
        lower('Histoire et patrimoine'),
        lower('Sciences et technologies'),
        lower('Santé et sciences de la vie'),
        lower('Éducation et formation'))
  AND NOT EXISTS (SELECT 1 FROM depots d WHERE d.category_id = c.id)
  AND NOT EXISTS (SELECT 1 FROM articles a WHERE a.category_id = c.id);

DELETE FROM tags t
WHERE lower(t.name) IN (
        lower('Tradition'),
        lower('Moderne'),
        lower('Éducation'),
        lower('Culture'),
        lower('Jeunesse'))
  AND NOT EXISTS (SELECT 1 FROM depot_tags dt WHERE dt.tag_id = t.id)
  AND NOT EXISTS (SELECT 1 FROM article_tags at WHERE at.tag_id = t.id);
